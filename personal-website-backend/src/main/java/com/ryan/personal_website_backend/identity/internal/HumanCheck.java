package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.VisitorAddress;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * "I'm not a robot" with Cloudflare Turnstile. The browser gets an answer from Cloudflare and sends it along; here we ask
 * Cloudflare whether that answer is real. Off until both keys are set.
 */
@Component
class HumanCheck {

    static final String HEADER = "X-Human-Check";

    private static final Logger log = LoggerFactory.getLogger(HumanCheck.class);
    private static final int LONGEST_ANSWER = 2048;
    /** Our own mistake or Cloudflare's, not the visitor's. */
    private static final List<String> NOT_THEIR_FAULT = List.of("missing-input-secret", "invalid-input-secret", "internal-error");

    private final RestClient client;
    private final String url;
    private final String siteKey;
    private final String secretKey;

    HumanCheck(@Value("${app.human-check.url}") String url, @Value("${app.human-check.site-key}") String siteKey, @Value("${app.human-check.secret-key}") String secretKey) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(4000);
        requests.setReadTimeout(4000);
        this.client = RestClient.builder().requestFactory(requests).build();
        this.url = url;
        this.siteKey = siteKey.trim();
        this.secretKey = secretKey.trim();
        if (this.siteKey.isEmpty() != this.secretKey.isEmpty()) log.error("The robot check is off: it needs both TURNSTILE_SITE_KEY and TURNSTILE_SECRET_KEY.");
        else log.info("The robot check is {}.", siteKey() == null ? "off" : "on");
    }

    /** For the page; null while the check is off. */
    String siteKey() {
        return siteKey.isEmpty() || secretKey.isEmpty() ? null : siteKey;
    }

    /**
     * Refuses the request when the visitor didn't pass. When Cloudflare can't be asked, people still get in: the limit on
     * tries keeps working, and nobody but Cloudflare or us can cause that.
     */
    void require(HttpServletRequest request) {
        if (siteKey() == null) return;
        String answer = request.getHeader(HEADER);
        if (answer == null || answer.isBlank() || answer.length() > LONGEST_ANSWER) throw failed();

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", secretKey);
        form.add("response", answer);
        form.add("remoteip", VisitorAddress.of(request).own());
        Map<?, ?> verdict;
        try {
            verdict = client.post().uri(url).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                    // A refusal can come with an error status; the reason is in the body either way.
                    .exchange((sent, response) -> response.getStatusCode().is5xxServerError() ? null : response.bodyTo(Map.class));
        } catch (RestClientException unavailable) {
            letIn(request, "The server can't reach Cloudflare: " + unavailable.getMessage());
            return;
        }
        if (verdict == null) {
            letIn(request, "Cloudflare is having problems.");
            return;
        }
        if (Boolean.TRUE.equals(verdict.get("success"))) return;
        List<?> reasons = verdict.get("error-codes") instanceof List<?> codes ? codes : List.of();
        if (reasons.stream().anyMatch(NOT_THEIR_FAULT::contains)) {
            letIn(request, "Cloudflare says " + reasons + ". Check TURNSTILE_SECRET_KEY.");
            return;
        }
        throw failed();
    }

    private static void letIn(HttpServletRequest request, String reason) {
        log.error("The robot check didn't work, letting the visitor in. {}", reason);
        request.setAttribute(ActivityNote.BROKEN, reason);
    }

    private static BadRequestException failed() {
        return new BadRequestException("Please confirm that you're not a robot, then try again.");
    }
}
