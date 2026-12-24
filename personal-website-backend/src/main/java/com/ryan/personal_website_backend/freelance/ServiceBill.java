package com.ryan.personal_website_backend.freelance;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * @param service the kind of service, e.g. {@code WEBSITE_HANDOVER}
 * @param packageEn the ready-made service it started from, in both languages; null for none
 * @param plan    only for websites
 * @param title   for the admin's lists, e.g. "Website, small plan"
 * @param amount  what to pay now in pounds; null when there is nothing to pay, or the client hasn't agreed to the list yet
 */
public record ServiceBill(UUID requestId, String clientName, String email, String phone, String service, String packageEn, String packageAr, String plan, String title, BigDecimal amount) {
}
