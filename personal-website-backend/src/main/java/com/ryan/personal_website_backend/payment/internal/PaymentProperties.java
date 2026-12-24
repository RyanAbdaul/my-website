package com.ryan.personal_website_backend.payment.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Where students should send money, until it is saved in the admin panel ({@link PaymentSettings}). A method is offered only when its receiving account is configured.
 *
 * <pre>
 * app.payments.currency=EGP
 * app.payments.instapay.address=yourname@instapay   (and/or .phone)
 * app.payments.vodafone-cash.number=010xxxxxxxx
 * </pre>
 */
@ConfigurationProperties("app.payments")
record PaymentProperties(String currency, String reviewTime, InstaPay instapay, VodafoneCash vodafoneCash) {

    PaymentProperties {
        if (currency == null || currency.isBlank()) currency = "EGP";
        if (reviewTime == null || reviewTime.isBlank()) reviewTime = "24–48 hours";
        if (instapay == null) instapay = new InstaPay(null, null, null);
        if (vodafoneCash == null) vodafoneCash = new VodafoneCash(null, null);
    }

    record InstaPay(String address, String phone, String accountName) {
    }

    record VodafoneCash(String number, String accountName) {
    }
}
