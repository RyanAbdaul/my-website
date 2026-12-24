package com.ryan.personal_website_backend.shared;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimitTest {

    private static final String CLOUDFLARE = "172.64.0.7";

    static class Door {
        @RateLimit(RateLimitTier.STRICT)
        public void knock() {
        }
    }

    private Door door;

    @BeforeEach
    void tenAMinute() {
        RateLimitAspect limits = new RateLimitAspect();
        ReflectionTestUtils.setField(limits, "strictRequests", 10);
        ReflectionTestUtils.setField(limits, "strictWindowSeconds", 60);
        AspectJProxyFactory proxy = new AspectJProxyFactory(new Door());
        proxy.addAspect(limits);
        door = proxy.getProxy();
    }

    @AfterEach
    void leave() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void oneVisitorAtTheLimitDoesNotStopTheOthers() {
        for (int i = 0; i < 10; i++) knock(CLOUDFLARE, "41.32.1.9");
        assertThatThrownBy(() -> knock(CLOUDFLARE, "41.32.1.9")).isInstanceOf(RateLimitExceededException.class);
        assertThatCode(() -> knock(CLOUDFLARE, "41.32.1.10")).doesNotThrowAnyException();
    }

    @Test
    void aMadeUpAddressDoesNotHelpSomeoneWhoGoesAroundTheSite() {
        for (int i = 0; i < 10; i++) knock("5.9.1.2", "1.1.1." + i);
        assertThatThrownBy(() -> knock("5.9.1.2", "1.1.1.99")).isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void madeUpAddressesThroughCloudflareRunOutToo() {
        for (int i = 0; i < 200; i++) knock(CLOUDFLARE, "9.9." + i / 100 + "." + i % 100);
        assertThatThrownBy(() -> knock(CLOUDFLARE, "9.9.9.9")).isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void theLastForwardedAddressCountsAndLongAddressesShareABlock() {
        assertThat(address("6.6.6.6, 5.9.1.2", "41.32.1.9")).isEqualTo(new VisitorAddress("5.9.1.2", null));
        assertThat(address("2a06:98c0:3600::103", "2a01:4f8:1:2::5")).isEqualTo(new VisitorAddress("2a01:4f8:1:2::5", "2a06:98c0:3600::103"));
        assertThat(address("2a06:98c0:3600::103", "2a01:4f8:1:2::5").household()).isEqualTo(address("2a06:98c0:3600::103", "2a01:4f8:1:2:9:9:9:9").household());
        assertThat(address(CLOUDFLARE, "<script>").own()).isEqualTo(CLOUDFLARE);
    }

    private void knock(String connected, String visitor) {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request(connected, visitor)));
        door.knock();
    }

    private static VisitorAddress address(String forwarded, String visitor) {
        return VisitorAddress.of(request(forwarded, visitor));
    }

    private static MockHttpServletRequest request(String forwarded, String visitor) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", forwarded);
        request.addHeader("X-Visitor-Address", visitor);
        return request;
    }
}
