package com.ryan.personal_website_backend.shared;

import jakarta.annotation.PostConstruct;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Aspect
@Component
public class RateLimitAspect {

    private static final Logger log = LoggerFactory.getLogger(RateLimitAspect.class);
    /** How many visitors at their limit may come through one of Cloudflare's addresses at the same time. */
    private static final int GATEWAY_VISITORS = 20;

    @Value("${app.rate-limit.relaxed.requests:60}")
    private int relaxedRequests;

    @Value("${app.rate-limit.relaxed.window-seconds:60}")
    private int relaxedWindowSeconds;

    @Value("${app.rate-limit.strict.requests:10}")
    private int strictRequests;

    @Value("${app.rate-limit.strict.window-seconds:60}")
    private int strictWindowSeconds;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @PostConstruct
    void logConfig() {
        log.info("RateLimitAspect initialized: relaxed={}/{}s, strict={}/{}s",
                relaxedRequests, relaxedWindowSeconds, strictRequests, strictWindowSeconds);
    }

    @Around("@annotation(com.ryan.personal_website_backend.shared.RateLimit)")
    public Object enforce(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        RateLimit rateLimit = AnnotationUtils.findAnnotation(method, RateLimit.class);
        RateLimitTier tier = rateLimit != null ? rateLimit.value() : RateLimitTier.RELAXED;

        int limit = tier == RateLimitTier.STRICT ? strictRequests : relaxedRequests;
        int windowSeconds = tier == RateLimitTier.STRICT ? strictWindowSeconds : relaxedWindowSeconds;

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) return joinPoint.proceed();
        VisitorAddress visitor = VisitorAddress.of(attributes.getRequest());
        count(visitor.household() + ":" + tier, limit, windowSeconds * 1000L);
        // Someone could send made-up visitor addresses through a Cloudflare account of their own, so all of one gateway's visitors have a limit too.
        if (visitor.gateway() != null) count("gateway " + visitor.gateway() + ":" + tier, limit * GATEWAY_VISITORS, windowSeconds * 1000L);

        return joinPoint.proceed();
    }

    private void count(String key, int limit, long windowMillis) {
        long now = System.currentTimeMillis();
        Window window = windows.computeIfAbsent(key, ignored -> new Window(now));
        synchronized (window) {
            if (now - window.start >= windowMillis) {
                window.start = now;
                window.count.set(0);
            }
            if (window.count.incrementAndGet() > limit) {
                log.warn("Rate limit exceeded for {}", key);
                throw new RateLimitExceededException("Too many requests, please try again later.");
            }
        }
    }

    /** Every visitor has a window of their own, so the old ones have to go. */
    @Scheduled(fixedDelay = 10 * 60_000)
    void forgetOldWindows() {
        long longest = Math.max(relaxedWindowSeconds, strictWindowSeconds) * 1000L;
        windows.values().removeIf(window -> System.currentTimeMillis() - window.start > longest);
    }

    private static final class Window {
        private volatile long start;
        private final AtomicInteger count = new AtomicInteger();

        private Window(long start) {
            this.start = start;
        }
    }
}
