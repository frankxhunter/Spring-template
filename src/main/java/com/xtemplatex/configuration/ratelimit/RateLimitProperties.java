package com.xtemplatex.configuration.ratelimit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RateLimitProperties {

    private final long capacity;
    private final long refillTokens;
    private final long refillPeriodSeconds;
    private final long cacheMaxSize;
    private final long cacheExpireAfterAccessMinutes;
    private final boolean trustProxy;

    public RateLimitProperties(
            @Value("${application.rate-limit.capacity:60}") long capacity,
            @Value("${application.rate-limit.refill-tokens:60}") long refillTokens,
            @Value("${application.rate-limit.refill-period-seconds:60}") long refillPeriodSeconds,
            @Value("${application.rate-limit.cache-max-size:10000}") long cacheMaxSize,
            @Value("${application.rate-limit.cache-expire-after-access-minutes:10}") long cacheExpireAfterAccessMinutes,
            @Value("${application.rate-limit.trust-proxy:false}") boolean trustProxy) {
        this.capacity = Math.max(1, capacity);
        this.refillTokens = Math.max(1, refillTokens);
        this.refillPeriodSeconds = Math.max(1, refillPeriodSeconds);
        this.cacheMaxSize = Math.max(1, cacheMaxSize);
        this.cacheExpireAfterAccessMinutes = Math.max(1, cacheExpireAfterAccessMinutes);
        this.trustProxy = trustProxy;
    }

    public long getCapacity() {
        return capacity;
    }

    public long getRefillTokens() {
        return refillTokens;
    }

    public long getRefillPeriodSeconds() {
        return refillPeriodSeconds;
    }

    public long getCacheMaxSize() {
        return cacheMaxSize;
    }

    public long getCacheExpireAfterAccessMinutes() {
        return cacheExpireAfterAccessMinutes;
    }

    public boolean isTrustProxy() {
        return trustProxy;
    }
}
