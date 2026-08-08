package com.example.AppStarter.components;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.Refill;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

/**
 * Stricter rate limiting for authentication endpoints (login, OTP, password reset).
 * Applied before the general rate limit filter.
 */
@Component
@Order(Integer.MIN_VALUE + 5)
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AuthRateLimitFilter.class);

    private final ProxyManager<String> proxyManager;
    private final RateLimitProperties properties;

    private static final List<String> AUTH_PATHS = List.of(
            "/auth/login",
            "/auth/generate-otp",
            "/auth/verify-otp",
            "/auth/change-password"
    );

    private static final List<String> SKIP = List.of(
            "/swagger-ui", "/v3/api-docs",
            "/webjars", "/actuator"
    );

    public AuthRateLimitFilter(ProxyManager<String> pm, RateLimitProperties props) {
        this.proxyManager = pm;
        this.properties = props;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String path = req.getRequestURI();
        if (SKIP.stream().anyMatch(path::startsWith)) {
            return true;
        }
        return AUTH_PATHS.stream().noneMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        try {
            String key = "rl:auth:" + resolveClientKey(req);
            log.debug(">>> [AUTH-RL] key={} path={}", key, req.getRequestURI());

            // Stricter limits for auth: use properties for capacity/refill
            Supplier<BucketConfiguration> cfg = () ->
                    BucketConfiguration.builder()
                            .addLimit(Bandwidth.classic(
                                    properties.getAuthCapacity(),
                                    Refill.intervally(
                                            properties.getAuthRefillTokens(),
                                            Duration.ofSeconds(properties.getAuthRefillSeconds()))))
                            .build();

            Bucket bucket = proxyManager.builder().build(key, cfg);
            ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

            res.setHeader("X-RateLimit-Limit", String.valueOf(properties.getAuthCapacity()));
            res.setHeader("X-RateLimit-Remaining",
                    String.valueOf(Math.max(0, probe.getRemainingTokens())));

            if (probe.isConsumed()) {
                chain.doFilter(req, res);
                return;
            }

            long retry = Math.max(1,
                    probe.getNanosToWaitForRefill() / 1_000_000_000);

            log.warn(">>> [AUTH-RL] BLOCKED key={} path={} retryAfter={}s",
                    key, req.getRequestURI(), retry);

            res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            res.setHeader("Retry-After", String.valueOf(retry));
            res.setContentType("application/json");
            res.getWriter().write(String.format(
                    "{\"error\":\"rate_limit_exceeded\",\"message\":\"Too many authentication attempts. Please try again later.\",\"retryAfterSeconds\":%d}", retry));
        } catch (Exception ex) {
            log.error(">>> [AUTH-RL] EXCEPTION — failing closed: {}", ex.getMessage(), ex);
            res.setStatus(503);
            res.setContentType("application/json");
            res.getWriter().write("{\"error\":\"service_unavailable\",\"message\":\"Authentication rate limiting service temporarily unavailable\"}");
        }
    }

    private String resolveClientKey(HttpServletRequest req) {
        String apiKey = req.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isBlank())
            return "key:" + apiKey;
        return "ip:" + req.getRemoteAddr();
    }
}