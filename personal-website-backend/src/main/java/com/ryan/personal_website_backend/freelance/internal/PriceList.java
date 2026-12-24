package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

enum Period { MONTH, YEAR, ONCE }

/** A server, at the price the hosting company charges. */
record Plan(@NotBlank String code, int vcpu, int ramGb, int diskGb, @Price BigDecimal usdMonth, @Price BigDecimal usdSetup, @Price BigDecimal usdBackup, boolean active) {
}

/** Dollars follow the exchange rate, pounds stay as they are. */
enum Currency { USD, EGP }

/**
 * @param adds     "BACKUP" or "SERVER": a part of the chosen plan that comes on top of {@code price}
 * @param provider the company whose own price this is; null for the admin's work
 * @param choice   only one extra with the same value can be chosen
 * @param group    where it stands on the page
 * @param techName the technical name, shown small under the plain one
 * @param advice   when it is worth it, and when it isn't
 * @param example  the same for an online clothes shop, which everyone knows
 * @param recommendedFrom the smallest server it is recommended for
 * @param custom   added in the admin panel
 * @param forHosting also for a website somebody else built; only for custom ones, the others are fixed
 */
record Extra(String code, @NotNull Period period, @Price BigDecimal price, @NotNull Currency currency, String adds, String provider,
             String choice, boolean active, @NotBlank String group, @Size(max = 80) String techName,
             @NotBlank @Size(max = 160) String nameEn, @NotBlank @Size(max = 160) String nameAr, @Size(max = 2000) String textEn, @Size(max = 2000) String textAr,
             @Size(max = 2000) String adviceEn, @Size(max = 2000) String adviceAr, @Size(max = 2000) String exampleEn, @Size(max = 2000) String exampleAr,
             String recommendedFrom, boolean custom, boolean forHosting) {
}

record AdminPrices(BigDecimal usdToEgp, Instant rateUpdatedAt, @NotNull List<@Valid Plan> plans, @NotNull List<@Valid Extra> extras) {
}

/** @param extras what each extra costs together with this plan, in pounds */
record PlanOffer(String code, int vcpu, int ramGb, int diskGb, BigDecimal usdMonth, BigDecimal monthly, BigDecimal setup, Map<String, BigDecimal> extras) {
}

/** @param atCost another company's own price; which company stays in the admin panel */
record ExtraOffer(String code, Period period, boolean atCost, String choice, String group, String techName, String nameEn, String nameAr,
                  String textEn, String textAr, String adviceEn, String adviceAr, String exampleEn, String exampleAr, String recommendedFrom) {
}

/** Which extras fit a service, and whether it needs a server. */
record ServiceOffer(ServiceKind kind, Hosting server, List<String> extras) {
}

/** @param withoutServer prices of the extras that cost the same on every server, and without one */
record Offers(BigDecimal usdToEgp, Instant rateUpdatedAt, List<PlanOffer> plans, List<ExtraOffer> extras,
              Map<String, BigDecimal> withoutServer, List<ServiceOffer> services) {

    /** The same offers with some extras for free, as a ready-made service can promise. */
    Offers withFree(Collection<String> free) {
        if (free.isEmpty()) return this;
        return new Offers(usdToEgp, rateUpdatedAt, plans.stream().map(p -> new PlanOffer(p.code(), p.vcpu(), p.ramGb(), p.diskGb(), p.usdMonth(),
                p.monthly(), p.setup(), without(p.extras(), free))).toList(), extras, without(withoutServer, free), services);
    }

    private static Map<String, BigDecimal> without(Map<String, BigDecimal> prices, Collection<String> free) {
        Map<String, BigDecimal> changed = new LinkedHashMap<>(prices);
        free.forEach(code -> changed.computeIfPresent(code, (same, price) -> BigDecimal.ZERO));
        return changed;
    }
}

/** A price line with its name in both languages. */
record LineView(String code, Period period, BigDecimal egp, String en, String ar) {
}

/** Prices in dollars are shown in pounds at the current rate. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PriceList {

    /** Comes by itself with a managed website. */
    static final String MANAGED = "MANAGED";
    private static final String LOAD_BALANCER = "LOAD_BALANCER";
    static final String SERVER = "SERVER";
    static final String SETUP = "SETUP";
    /** The fixed price of a ready-made service. */
    static final String WORK = "WORK";
    private static final BigDecimal STEP = BigDecimal.valueOf(5);

    private final JdbcTemplate jdbc;
    private final ExchangeRate exchangeRate;

    Offers offers() {
        return offers(null);
    }

    /** @param keep a server that is offered even when it is hidden, because the client already has it */
    Offers offers(String keep) {
        Rate rate = exchangeRate.current();
        List<Extra> extras = extras().stream().filter(Extra::active).toList();
        Map<String, BigDecimal> withoutServer = new LinkedHashMap<>();
        extras.stream().filter(extra -> extra.adds() == null).forEach(extra -> withoutServer.put(extra.code(), price(extra, BigDecimal.ZERO, rate.usdToEgp())));
        return new Offers(rate.usdToEgp(), rate.updatedAt(),
                plans().stream().filter(plan -> plan.active() || plan.code().equals(keep)).map(plan -> offer(plan, extras, rate.usdToEgp())).toList(),
                extras.stream().map(e -> new ExtraOffer(e.code(), e.period(), e.provider() != null, e.choice(), e.group(), e.techName(), e.nameEn(), e.nameAr(),
                        e.textEn(), e.textAr(), e.adviceEn(), e.adviceAr(), e.exampleEn(), e.exampleAr(), e.recommendedFrom())).toList(),
                withoutServer,
                Arrays.stream(ServiceKind.values()).map(kind -> new ServiceOffer(kind, kind.server,
                        extras.stream().filter(extra -> fits(kind, extra)).map(Extra::code).toList())).toList());
    }

    private static boolean fits(ServiceKind kind, Extra extra) {
        if (!extra.custom()) return kind.extras.contains(extra.code());
        return kind == ServiceKind.WEBSITE_HANDOVER || kind == ServiceKind.WEBSITE_MANAGED || kind == ServiceKind.HOST_WEBSITE && extra.forHosting();
    }

    /** Hidden extras keep their name here, because someone may have them. */
    List<LineView> named(List<PriceLine> lines) {
        Map<String, String[]> names = new HashMap<>(Map.of(SERVER, new String[]{"Server", "السيرفر"}, SETUP, new String[]{"Starting the server", "تجهيز السيرفر"},
                WORK, new String[]{"My work", "شغلي"}));
        jdbc.query("SELECT code, name_en, name_ar FROM service_extras", row -> {
            names.put(row.getString(1), new String[]{row.getString(2), row.getString(3)});
        });
        return lines.stream().map(line -> {
            String[] name = line.title() != null ? new String[]{line.title(), line.title()} : names.getOrDefault(line.code(), new String[]{line.code(), line.code()});
            return new LineView(line.code(), line.period(), line.egp(), name[0], name[1]);
        }).toList();
    }

    /** What a new request costs. Extras that don't fit the service are left out. */
    static List<PriceLine> quote(Offers offers, ServiceKind kind, String planCode, Set<String> asked) {
        Set<String> wanted = fitting(offers, kind, asked);
        if (kind == ServiceKind.WEBSITE_MANAGED) wanted.add(MANAGED);
        boolean noServer = kind.server == Hosting.NONE || kind.server == Hosting.OPTIONAL && blank(planCode);
        PlanOffer plan = noServer ? null : plan(offers, planCode);
        if (kind == ServiceKind.HOST_DATABASE) {
            if (plan != null) wanted.removeIf(PriceList::external);
            else if (wanted.stream().noneMatch(PriceList::external)) throw new BadRequestException("Choose a size for the database.");
        }
        List<PriceLine> lines = new ArrayList<>();
        if (plan != null) lines.addAll(server(plan, wanted.contains(LOAD_BALANCER)));
        lines.addAll(extras(offers, plan, wanted));
        return lines;
    }

    /** What a change adds to a project: another server, extras they don't have yet, and extras whose price depends on the server. */
    static List<PriceLine> additions(Offers offers, ServiceRequest request, String planCode, Set<String> asked) {
        ServiceKind kind = request.getService();
        Set<String> owned = request.getLines().stream().map(PriceLine::code).collect(Collectors.toSet());
        Set<String> wanted = fitting(offers, kind, asked);
        wanted.removeAll(owned);
        boolean moves = kind.server != Hosting.NONE && !blank(planCode) && !planCode.equals(request.getPlan());
        PlanOffer plan = moves ? plan(offers, planCode) : request.getPlan() == null ? null : plan(offers, request.getPlan());
        if (kind == ServiceKind.HOST_DATABASE && plan != null) wanted.removeIf(PriceList::external);
        List<PriceLine> lines = new ArrayList<>();
        if (moves) {
            lines.addAll(server(plan, owned.contains(LOAD_BALANCER) || wanted.contains(LOAD_BALANCER)));
            owned.stream().filter(code -> plan.extras().containsKey(code) && !offers.withoutServer().containsKey(code)).forEach(wanted::add);
        } else if (plan != null && wanted.contains(LOAD_BALANCER) && plan.setup().signum() > 0) {
            lines.add(new PriceLine(SETUP, Period.ONCE, plan.setup()));
        }
        lines.addAll(extras(offers, plan, wanted));
        return lines;
    }

    /** The project's lines after a change: a new server or database takes the place of the old one. */
    static List<PriceLine> merge(ServiceKind kind, List<PriceLine> has, List<PriceLine> added) {
        List<PriceLine> after = new ArrayList<>(has);
        for (PriceLine line : added) {
            if (line.title() == null) {
                after.removeIf(old -> old.title() == null && (old.code().equals(line.code()) || database(old.code()) && database(line.code())
                        || kind == ServiceKind.HOST_DATABASE && line.code().equals(SERVER) && external(old.code())));
            }
            after.add(line);
        }
        return after;
    }

    static BigDecimal sum(List<PriceLine> lines, Period period) {
        return lines.stream().filter(line -> line.period() == period).map(PriceLine::egp).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static Set<String> fitting(Offers offers, ServiceKind kind, Set<String> asked) {
        Set<String> wanted = new HashSet<>(asked);
        wanted.retainAll(offers.services().stream().filter(service -> service.kind() == kind).findFirst().orElseThrow().extras());
        Set<String> choices = new HashSet<>();
        for (ExtraOffer extra : offers.extras()) {
            if (extra.choice() != null && wanted.contains(extra.code()) && !choices.add(extra.choice())) {
                throw new BadRequestException("Choose only one database.");
            }
        }
        return wanted;
    }

    private static PlanOffer plan(Offers offers, String code) {
        return offers.plans().stream().filter(p -> p.code().equals(code)).findFirst().orElseThrow(() -> new BadRequestException("Choose a plan."));
    }

    /** The load balancer's second server has to be started too. */
    private static List<PriceLine> server(PlanOffer plan, boolean two) {
        List<PriceLine> lines = new ArrayList<>(List.of(new PriceLine(SERVER, Period.MONTH, plan.monthly())));
        if (plan.setup().signum() > 0) lines.add(new PriceLine(SETUP, Period.ONCE, two ? plan.setup().add(plan.setup()) : plan.setup()));
        return lines;
    }

    private static List<PriceLine> extras(Offers offers, PlanOffer plan, Set<String> wanted) {
        Map<String, BigDecimal> prices = plan == null ? offers.withoutServer() : plan.extras();
        return offers.extras().stream().filter(extra -> wanted.contains(extra.code()) && prices.containsKey(extra.code()))
                .map(extra -> new PriceLine(extra.code(), extra.period(), prices.get(extra.code()))).toList();
    }

    private static boolean external(String code) {
        return code.startsWith("NEON_");
    }

    private static boolean database(String code) {
        return code.equals("DATABASE") || external(code);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    AdminPrices admin() {
        Rate rate = exchangeRate.current();
        return new AdminPrices(rate.usdToEgp(), rate.updatedAt(), plans(), extras());
    }

    /** Changes prices, texts and what is offered. */
    @Transactional
    AdminPrices update(AdminPrices request) {
        for (Plan plan : request.plans()) {
            jdbc.update("UPDATE service_plans SET usd_month = ?, usd_setup = ?, usd_backup = ?, active = ? WHERE code = ?",
                    plan.usdMonth(), plan.usdSetup(), plan.usdBackup(), plan.active(), plan.code());
        }
        for (Extra extra : request.extras()) {
            jdbc.update("""
                    UPDATE service_extras SET price = ?, currency = ?, active = ?, tech_name = ?, name_en = ?, name_ar = ?, text_en = ?, text_ar = ?,
                        advice_en = ?, advice_ar = ?, example_en = ?, example_ar = ?, recommended_from = ? WHERE code = ?""",
                    extra.price(), extra.currency().name(), extra.active(), text(extra.techName()), extra.nameEn().trim(), extra.nameAr().trim(),
                    text(extra.textEn()), text(extra.textAr()), text(extra.adviceEn()), text(extra.adviceAr()),
                    text(extra.exampleEn()), text(extra.exampleAr()), text(extra.recommendedFrom()), extra.code());
            // Where the fixed ones stand, how often they are paid and what they fit is part of the code.
            jdbc.update("UPDATE service_extras SET group_code = ?, period = ?, for_hosting = ? WHERE code = ? AND custom",
                    extra.group(), extra.period().name(), extra.forHosting(), extra.code());
        }
        return admin();
    }

    @Transactional
    AdminPrices add(Extra extra) {
        jdbc.update("""
                INSERT INTO service_extras (code, position, period, price, currency, active, group_code, tech_name, name_en, name_ar, text_en, text_ar,
                    advice_en, advice_ar, example_en, example_ar, recommended_from, custom, for_hosting)
                VALUES (?, (SELECT MAX(position) + 1 FROM service_extras), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, ?)""",
                "X_" + UUID.randomUUID().toString().substring(0, 13).replace("-", "").toUpperCase(Locale.ROOT), extra.period().name(), extra.price(), extra.currency().name(),
                extra.active(), extra.group(), text(extra.techName()), extra.nameEn().trim(), extra.nameAr().trim(), text(extra.textEn()), text(extra.textAr()),
                text(extra.adviceEn()), text(extra.adviceAr()), text(extra.exampleEn()), text(extra.exampleAr()), text(extra.recommendedFrom()), extra.forHosting());
        ActivityNote.about(extra.nameEn().trim());
        return admin();
    }

    private static String text(String value) {
        return blank(value) ? null : value.trim();
    }

    private List<Plan> plans() {
        return jdbc.query("SELECT * FROM service_plans ORDER BY position", (row, n) -> new Plan(row.getString("code"), row.getInt("vcpu"),
                row.getInt("ram_gb"), row.getInt("disk_gb"), row.getBigDecimal("usd_month"), row.getBigDecimal("usd_setup"),
                row.getBigDecimal("usd_backup"), row.getBoolean("active")));
    }

    private List<Extra> extras() {
        return jdbc.query("SELECT * FROM service_extras ORDER BY position, price, code", (row, n) -> new Extra(row.getString("code"),
                Period.valueOf(row.getString("period")), row.getBigDecimal("price"),
                Currency.valueOf(row.getString("currency")), row.getString("adds"), row.getString("provider"), row.getString("choice"), row.getBoolean("active"),
                row.getString("group_code"), row.getString("tech_name"), row.getString("name_en"), row.getString("name_ar"), row.getString("text_en"), row.getString("text_ar"),
                row.getString("advice_en"), row.getString("advice_ar"), row.getString("example_en"), row.getString("example_ar"), row.getString("recommended_from"), row.getBoolean("custom"), row.getBoolean("for_hosting")));
    }

    private static PlanOffer offer(Plan plan, List<Extra> extras, BigDecimal rate) {
        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        for (Extra extra : extras) {
            BigDecimal fromPlan = switch (extra.adds()) {
                case "BACKUP" -> plan.usdBackup();
                case "SERVER" -> plan.usdMonth();
                case null, default -> BigDecimal.ZERO;
            };
            prices.put(extra.code(), price(extra, fromPlan, rate));
        }
        return new PlanOffer(plan.code(), plan.vcpu(), plan.ramGb(), plan.diskGb(), plan.usdMonth(),
                pounds(plan.usdMonth(), rate), pounds(plan.usdSetup(), rate), prices);
    }

    private static BigDecimal price(Extra extra, BigDecimal fromPlan, BigDecimal rate) {
        return extra.currency() == Currency.EGP ? extra.price().add(pounds(fromPlan, rate)) : pounds(extra.price().add(fromPlan), rate);
    }

    /** Rounded up to 5 pounds, so the server's cost is always covered. */
    static BigDecimal pounds(BigDecimal usd, BigDecimal rate) {
        return usd.multiply(rate).divide(STEP, 0, RoundingMode.CEILING).multiply(STEP);
    }
}
