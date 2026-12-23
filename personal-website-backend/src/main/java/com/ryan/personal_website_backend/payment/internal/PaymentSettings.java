package com.ryan.personal_website_backend.payment.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

/** The InstaPay details saved in the admin panel. A single row, which exists only once they have been saved. */
@Entity
@Table(name = "payment_settings")
@Getter
@Setter
@NoArgsConstructor
class PaymentSettings {

    static final int SINGLETON_ID = 1;

    @Id
    private Integer id = SINGLETON_ID;

    @Column(name = "instapay_address")
    private String instapayAddress;

    @Column(name = "instapay_phone")
    private String instapayPhone;

    @Column(name = "instapay_qr_url")
    private String instapayQrUrl;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}

interface PaymentSettingsRepo extends JpaRepository<PaymentSettings, Integer> {
}
