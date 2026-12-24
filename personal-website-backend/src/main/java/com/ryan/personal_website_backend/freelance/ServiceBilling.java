package com.ryan.personal_website_backend.freelance;

import java.math.BigDecimal;
import java.util.UUID;

/** What a client owes for a service. Used by payments, the way courses offer their price and access. */
public interface ServiceBilling {

    /** Throws {@code NotFoundException} for an unknown or deleted request. */
    ServiceBill bill(UUID requestId);

    /** Takes an approved payment off what is due. Does nothing when the request is gone. */
    void settle(UUID requestId, BigDecimal paid);
}
