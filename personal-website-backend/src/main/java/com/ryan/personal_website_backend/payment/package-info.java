/**
 * Manual payments for paid courses, paths, packages and services (InstaPay, Vodafone Cash): the student or client pays, uploads the receipt,
 * the admin approves (access is granted) or rejects and refunds. Announces new submissions with
 * {@link com.ryan.personal_website_backend.payment.PaymentSubmitted} and the decision with
 * {@link com.ryan.personal_website_backend.payment.PaymentReviewed}.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Payments")
package com.ryan.personal_website_backend.payment;
