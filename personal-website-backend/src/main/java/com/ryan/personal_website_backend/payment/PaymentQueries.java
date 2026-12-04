package com.ryan.personal_website_backend.payment;

import java.util.List;
import java.util.UUID;

/** Read-only payment information for other modules (the admin back office). */
public interface PaymentQueries {

    List<PaymentView> forStudent(UUID studentId);

    PaymentStats stats();
}
