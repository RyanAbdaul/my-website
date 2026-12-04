package com.ryan.personal_website_backend.payment;

import java.math.BigDecimal;

public record PaymentStats(long pending, long approved, long rejectedAwaitingRefund, long refunded,
                           BigDecimal pendingAmount, BigDecimal revenueTotal, BigDecimal revenueLast30Days,
                           String currency) {
}
