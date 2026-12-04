/**
 * Manual payments for paid courses (InstaPay, Vodafone Cash): the student pays, uploads the receipt,
 * the admin approves (access is granted) or rejects and refunds. Announces new submissions with
 * {@link com.ryan.personal_website_backend.payment.PaymentSubmitted}.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Payments")
package com.ryan.personal_website_backend.payment;
