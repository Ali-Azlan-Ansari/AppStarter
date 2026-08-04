package com.example.AppStarter.components;

import com.example.AppStarter.config.RateLimitProperties;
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

@Component
@Order(Integer.MIN_VALUE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(RateLimitFilter.class);

    private final ProxyManager<String> proxyManager;
    private final RateLimitProperties  properties;

    private static final List<String> SKIP = List.of(
            "/swagger-ui", "/v3/api-docs",
            "/webjars", "/actuator"
    );

    public RateLimitFilter(ProxyManager<String> pm,
                           RateLimitProperties props) {
        this.proxyManager = pm;
        this.properties   = props;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String path = req.getRequestURI();
        return SKIP.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        try {
            String key = "rl:" + resolveClientKey(req);
            log.info(">>> [RL] key={}", key);

            Supplier<BucketConfiguration> cfg = () ->
                    BucketConfiguration.builder()
                            .addLimit(Bandwidth.classic(
                                    properties.getCapacity(),
                                    Refill.intervally(
                                            properties.getRefillTokens(),
                                            Duration.ofSeconds(
                                                    properties.getRefillSeconds()))))
                            .build();

            log.info(">>> [RL] capacity={} refillTokens={} refillSeconds={}",
                    properties.getCapacity(),
                    properties.getRefillTokens(),
                    properties.getRefillSeconds());

            Bucket bucket = proxyManager.builder().build(key, cfg);
            log.info(">>> [RL] bucket class={}", bucket.getClass().getName());

            ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
            log.info(">>> [RL] consumed={} remaining={} nanosToWait={}",
                    probe.isConsumed(),
                    probe.getRemainingTokens(),
                    probe.getNanosToWaitForRefill());

            res.setHeader("X-RateLimit-Limit",
                    String.valueOf(properties.getCapacity()));
            res.setHeader("X-RateLimit-Remaining",
                    String.valueOf(Math.max(0, probe.getRemainingTokens())));

            if (probe.isConsumed()) {
                chain.doFilter(req, res);
                return;
            }

            long retry = Math.max(1,
                    probe.getNanosToWaitForRefill() / 1_000_000_000);

            log.warn(">>> [RL] BLOCKED key={} path={} retryAfter={}s",
                    key, req.getRequestURI(), retry);

            res.setStatus(429);
            res.setHeader("Retry-After", String.valueOf(retry));
            res.setContentType("application/json");
            res.getWriter().write(String.format(
                    "{\"error\":\"rate_limit_exceeded\",\"retryAfterSeconds\":%d}", retry));
        } catch (Exception ex) {
            log.error(">>> [RL] EXCEPTION — failing open: {}", ex.getMessage(), ex);
            chain.doFilter(req, res);
        }
    }

    private String resolveClientKey(HttpServletRequest req) {
        String apiKey = req.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isBlank())
            return "key:" + apiKey;
        return "ip:" + extractRealIp(req);
    }

    private String extractRealIp(HttpServletRequest req) {
        for (String h : new String[]{
                "X-Forwarded-For", "X-Real-IP", "CF-Connecting-IP"}) {
            String v = req.getHeader(h);
            if (v != null && !v.isBlank())
                return v.split(",")[0].trim();
        }
        String ip = req.getRemoteAddr();
        // Normalize IPv6 loopback — fixes local dev issues
        return ("::1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip))
                ? "127.0.0.1" : ip;
    }
}