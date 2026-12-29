package com.ryan.personal_website_backend.payment.internal;

import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.payment.PaymentMethod;
import com.ryan.personal_website_backend.payment.PaymentStatus;
import com.ryan.personal_website_backend.shared.PageResponse;
import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@EnableConfigurationProperties(PaymentProperties.class)
class PaymentController {

    private final PaymentService payments;
    private final StudentDirectory studentDirectory;

    // ------------------------------------------------------------ student

    @GetMapping("/payments/methods")
    PaymentOptionsResponse methods() {
        return payments.options();
    }

    @PostMapping(path = "/payments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @RateLimit(RateLimitTier.STRICT)
    MyPaymentResponse submit(@RequestParam(required = false) UUID courseId,
                             @RequestParam(required = false) UUID pathId,
                             @RequestParam PaymentMethod method,
                             @RequestParam String senderAccount,
                             @RequestParam String contactPhone,
                             @RequestParam(required = false) String note,
                             @RequestParam MultipartFile receipt,
                             Authentication authentication) {
        return payments.submit(studentDirectory.requireByEmail(authentication.getName()), courseId, pathId, method,
                senderAccount, contactPhone, note, receipt);
    }

    @GetMapping("/payments/me")
    List<MyPaymentResponse> mine(Authentication authentication) {
        return payments.mine(studentDirectory.requireByEmail(authentication.getName()).id());
    }

    @GetMapping("/payments/services/{requestId}")
    ServicePaymentResponse servicePage(@PathVariable UUID requestId) {
        return payments.servicePage(requestId);
    }

    @PostMapping(path = "/payments/services/{requestId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @RateLimit(RateLimitTier.STRICT)
    ServicePaymentResponse payForService(@PathVariable UUID requestId,
                                         @RequestParam PaymentMethod method,
                                         @RequestParam String senderAccount,
                                         @RequestParam(required = false) String note,
                                         @RequestParam MultipartFile receipt) {
        return payments.submitForService(requestId, method, senderAccount, note, receipt);
    }

    // ------------------------------------------------------------ admin

    @GetMapping("/admin/payments")
    PageResponse<AdminPaymentResponse> search(@RequestParam(required = false) Set<PaymentStatus> status,
                                              @RequestParam(required = false) String q,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return payments.search(status, q, page, size);
    }

    @GetMapping("/admin/payment-settings")
    MoneySettings moneySettings() {
        return payments.moneySettings();
    }

    @PutMapping("/admin/payment-settings")
    MoneySettings updateMoneySettings(@Valid @RequestBody MoneySettings request) {
        return payments.updateMoneySettings(request);
    }

    @GetMapping("/admin/payments/{id}")
    AdminPaymentResponse get(@PathVariable UUID id) {
        return payments.get(id);
    }

    @GetMapping("/admin/payments/{id}/receipt")
    ResponseEntity<Resource> receipt(@PathVariable UUID id) {
        Resource receipt = payments.receipt(id);
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(receipt).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .cacheControl(CacheControl.noStore())
                .body(receipt);
    }

    @PostMapping("/admin/payments/{id}/approve")
    AdminPaymentResponse approve(@PathVariable UUID id, @Valid @RequestBody(required = false) ApproveRequest request) {
        return payments.approve(id, request);
    }

    @PostMapping("/admin/payments/{id}/reject")
    AdminPaymentResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectRequest request) {
        return payments.reject(id, request);
    }

    @PostMapping("/admin/payments/{id}/refund")
    AdminPaymentResponse refund(@PathVariable UUID id, @Valid @RequestBody(required = false) RefundRequest request) {
        return payments.markRefunded(id, request);
    }
}
