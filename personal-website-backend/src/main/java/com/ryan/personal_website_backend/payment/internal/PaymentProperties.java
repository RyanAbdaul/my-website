package com.ryan.personal_website_backend.payment.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Where students should send money. InstaPay details saved in the admin panel ({@link PaymentSettings}) replace
 * the address and phone given here. A method is offered only when its receiving account is configured.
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
        boolean configured() {
            return hasText(number);
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
