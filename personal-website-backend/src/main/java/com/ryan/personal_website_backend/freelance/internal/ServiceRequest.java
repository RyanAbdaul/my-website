package com.ryan.personal_website_backend.freelance.internal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Whether a service runs on a server the client pays for. */
enum Hosting { NONE, OPTIONAL, REQUIRED }

enum ServiceKind {
    WEBSITE_CODE("Website code", "the code of a website, for free", Hosting.NONE, Set.of()),
    WEBSITE_HANDOVER("Website", "a website to run themselves", Hosting.REQUIRED, Extras.WEBSITE),
    WEBSITE_MANAGED("Managed website", "a website you run for them", Hosting.REQUIRED, Extras.WEBSITE),
    HOST_FRONTEND("Front end hosting", "their front end online, for free", Hosting.NONE, Set.of("DOMAIN", "EMAIL")),
    HOST_WEBSITE("Website hosting", "their own website hosted", Hosting.REQUIRED, Extras.HOSTING),
    /** On its own server, or at the external database service without one. */
    HOST_DATABASE("Database hosting", "a database hosted", Hosting.OPTIONAL, Extras.DATABASE),
    BUG_FIX("Bug fix", "a bug to fix", Hosting.NONE, Set.of()),
    FEATURE("New feature", "a feature to build", Hosting.NONE, Set.of()),
    /** A service of the catalogue without a server; its own title says what it is. */
    CUSTOM("Service", "one of your services", Hosting.NONE, Set.of());

    final String title;
    /** How the admin's notification names it. */
    final String wish;
    final Hosting server;
    /** Codes of the extras that make sense with it. */
    final Set<String> extras;

    ServiceKind(String title, String wish, Hosting server, Set<String> extras) {
        this.title = title;
        this.wish = wish;
        this.server = server;
        this.extras = extras;
    }

    private static final class Extras {
        static final Set<String> DATABASE = Set.of("DATABASE", "NEON_1", "NEON_5", "NEON_10", "NEON_50", "NEON_100", "BACKUPS", "FIREWALL", "MONITORING");
        static final Set<String> HOSTING = with(DATABASE, "MANAGED", "DDOS_CDN", "CACHING", "LOAD_BALANCER", "DOMAIN", "EMAIL");
        /** The rest is work on the website itself, which has to be mine. */
        static final Set<String> WEBSITE = with(HOSTING, "ADMIN_PANEL", "PAYMENTS", "LANGUAGES", "SEO");

        private static Set<String> with(Set<String> some, String... more) {
            Set<String> all = new HashSet<>(some);
            all.addAll(Set.of(more));
            return Set.copyOf(all);
        }
    }
}

/** The client sees these as steps: received, agreed, building, their review, delivered. */
enum RequestStatus { NEW, CONTACTED, AGREED, IN_PROGRESS, REVIEW, DONE, DECLINED }

/** The payment part of the client's page: not there for free work, locked until they agree to the list, then open. */
enum PaymentDoor { NONE, LOCKED, OPEN }

/** @param title only for an offer, which has its own words instead of a known code */
@Embeddable
record PriceLine(@Column(nullable = false) String code, @Enumerated(EnumType.STRING) @Column(nullable = false) Period period,
                 @Column(nullable = false) BigDecimal egp, @Column(length = 200) String title) {

    PriceLine(String code, Period period, BigDecimal egp) {
        this(code, period, egp, null);
    }
}

@Embeddable
record RequestFile(@Column(name = "file_key", nullable = false) String key, @Column(name = "file_name", nullable = false) String name,
                   @Column(name = "file_size", nullable = false) long size) {
}

@Entity
@Table(name = "service_requests")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
class ServiceRequest {

    private static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");

    @Id
    private UUID id = UUID.randomUUID();
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ServiceKind service;
    /** The account it was sent from; null for requests from before one was needed, and for deleted accounts. */
    @Column(name = "student_id")
    private UUID studentId;
    /** The ready-made service it started from; null for none. */
    @Column(name = "package_en", length = 160)
    private String packageEn;
    @Column(name = "package_ar", length = 160)
    private String packageAr;
    /** Codes of the extras that service promised for free, separated by commas. */
    @Column(name = "free_extras", nullable = false, length = 1000)
    private String freeExtras = "";
    /** The server they have now; null without one. */
    @Column(length = 32)
    private String plan;
    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;
    @Column(nullable = false, length = 32)
    private String phone;
    @Column(nullable = false)
    private String email;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;
    @Column(name = "sample_url", length = 500)
    private String sampleUrl;
    @Column(name = "usd_to_egp")
    private BigDecimal usdToEgp;
    /** What the client owes, in pounds. Null: nothing yet, or everything is paid. */
    @Column(name = "amount_due")
    private BigDecimal amountDue;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RequestStatus status = RequestStatus.NEW;
    @Column(name = "admin_note", columnDefinition = "TEXT")
    private String adminNote;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "preview_url", length = 500)
    private String previewUrl;
    /** What the client has to send or decide before work can go on. */
    @Column(name = "waiting_for", length = 500)
    private String waitingFor;
    /** A pause on top of the step it is at. */
    @Column(name = "on_hold", nullable = false)
    private boolean onHold;
    /** The client reads this. */
    @Column(name = "hold_reason", length = 500)
    private String holdReason;
    /** Roughly how many parts the work has. Each update fills one of them on the client's progress bar. */
    @Column(name = "planned_updates", nullable = false)
    private int plannedUpdates = 10;
    /** The terms. The client sees them as soon as this is filled in. */
    @Column(columnDefinition = "TEXT")
    private String included;
    @Column(name = "change_rounds")
    private Integer changeRounds;
    @Column(name = "change_rounds_used", nullable = false)
    private int changeRoundsUsed;
    @Column(name = "delivery_date")
    private LocalDate deliveryDate;
    @Column(name = "refund_rule", columnDefinition = "TEXT")
    private String refundRule;
    @Column(name = "agreed_at")
    private Instant agreedAt;

    /** What the client has now, and what was paid once. Accepted changes are merged into it. */
    @ElementCollection
    @CollectionTable(name = "service_request_lines", joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    private List<PriceLine> lines = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "service_request_files", joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    private List<RequestFile> files = new ArrayList<>();

    /** What can be paid now. The client agrees to the list first, unless the work began without one. */
    BigDecimal payable() {
        return waitsForYes() || status == RequestStatus.DECLINED ? null : amountDue;
    }

    PaymentDoor paymentDoor() {
        // A bug or a new feature gets its price after a look; everything else had its price, or none, from the start.
        boolean free = amountDue == null && (!lines.isEmpty() || service == ServiceKind.WEBSITE_CODE || service == ServiceKind.HOST_FRONTEND);
        if (status == RequestStatus.DECLINED || free) return PaymentDoor.NONE;
        return waitsForYes() ? PaymentDoor.LOCKED : PaymentDoor.OPEN;
    }

    /** The promised day has passed, and it is still my turn. */
    boolean late() {
        return deliveryDate != null && !onHold && (status == RequestStatus.AGREED || status == RequestStatus.IN_PROGRESS) && deliveryDate.isBefore(LocalDate.now(CAIRO));
    }

    private boolean waitsForYes() {
        return agreedAt == null && (included != null || status == RequestStatus.NEW || status == RequestStatus.CONTACTED);
    }
}

/** What the admin reads: "Website", or the name of the ready-made service. */
final class ServiceNames {

    private ServiceNames() {
    }

    static String title(ServiceRequest request) {
        return request.getPackageEn() != null ? request.getPackageEn() : request.getService().title;
    }

    static String wish(ServiceRequest request) {
        return request.getPackageEn() != null ? "“" + request.getPackageEn() + "”" : request.getService().wish;
    }
}

interface ServiceRequestRepo extends JpaRepository<ServiceRequest, UUID> {

    List<ServiceRequest> findByStudentIdOrderByCreatedAtDesc(UUID studentId);

    Page<ServiceRequest> findByStatus(RequestStatus status, Pageable pageable);

    List<ServiceRequest> findByStatusOrderByCreatedAtAsc(RequestStatus status, Pageable pageable);
}
