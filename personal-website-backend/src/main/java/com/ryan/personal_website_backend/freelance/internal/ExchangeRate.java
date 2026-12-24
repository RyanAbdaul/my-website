package com.ryan.personal_website_backend.freelance.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** @param updatedAt when the server last got this rate */
record Rate(BigDecimal usdToEgp, Instant updatedAt) {
}

/** What a dollar costs in Egyptian pounds. Kept in the database, so prices still show when the rate service is down. */
@Component
class ExchangeRate {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRate.class);
    /** Anything outside is a mistake of the rate service, not a real price. */
    private static final double LOWEST = 10, HIGHEST = 1000;

    private final JdbcTemplate jdbc;
    private final RestClient client;
    private final String url;

    ExchangeRate(JdbcTemplate jdbc, @Value("${app.exchange-rate-url}") String url) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(5000);
        requests.setReadTimeout(5000);
        this.jdbc = jdbc;
        this.client = RestClient.builder().requestFactory(requests).build();
        this.url = url;
    }

    Rate current() {
        return jdbc.queryForObject("SELECT usd_to_egp, updated_at FROM exchange_rate WHERE id = 1",
                (row, n) -> new Rate(row.getBigDecimal(1), row.getTimestamp(2).toInstant()));
    }

    /** The service publishes a new rate once a day. */
    @Scheduled(fixedDelay = 6 * 60 * 60_000, initialDelay = 5_000)
    void refresh() {
        try {
            store(client.get().uri(url).retrieve().body(Map.class));
        } catch (RestClientException unavailable) {
            log.warn("No new exchange rate, keeping the last one: {}", unavailable.getMessage());
        }
    }

    void store(Map<?, ?> answer) {
        Object egp = answer != null && answer.get("rates") instanceof Map<?, ?> rates ? rates.get("EGP") : null;
        if (!(egp instanceof Number rate) || !(rate.doubleValue() >= LOWEST && rate.doubleValue() <= HIGHEST)) {
            log.warn("Ignored a strange exchange rate: {}", egp);
            return;
        }
        jdbc.update("UPDATE exchange_rate SET usd_to_egp = ?, updated_at = now() WHERE id = 1", new BigDecimal(rate.toString()));
    }
}
