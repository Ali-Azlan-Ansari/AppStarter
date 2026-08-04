package com.example.AppStarter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Bound from `app.rate-limit.*` in application.yml.
 * Kept as plain config so limits can be tuned per environment
 * without touching code.
 */
@Component
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    private long capacity      = 100;
    private long refillTokens  = 100;
    private long refillSeconds = 60;
    private long bucketTtlSeconds = 3600;

    // getters and setters for all 4 fields
    public long getCapacity() { return capacity; }
    public void setCapacity(long v) { capacity = v; }

    public long getRefillTokens() { return refillTokens; }
    public void setRefillTokens(long v) { refillTokens = v; }

    public long getRefillSeconds() { return refillSeconds; }
    public void setRefillSeconds(long v) { refillSeconds = v; }

    public long getBucketTtlSeconds() { return bucketTtlSeconds; }
    public void setBucketTtlSeconds(long v) { bucketTtlSeconds = v; }
}