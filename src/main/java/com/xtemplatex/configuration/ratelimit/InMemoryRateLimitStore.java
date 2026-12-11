package com.xtemplatex.configuration.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class InMemoryRateLimitStore implements RateLimitStore {

    private final RateLimitProperties properties;
    private final Cache<String, Bucket> buckets;

    public InMemoryRateLimitStore(RateLimitProperties properties) {
        this.properties = properties;
        this.buckets = Caffeine.newBuilder()
                .maximumSize(properties.getCacheMaxSize())
                .expireAfterAccess(Duration.ofMinutes(properties.getCacheExpireAfterAccessMinutes()))
                .build();
    }

    @Override
    public Bucket resolveBucket(String key) {
        return buckets.get(key, ignored -> createBucket());
    }

    private Bucket createBucket() {
        Bandwidth limit = Bandwidth.classic(
                properties.getCapacity(),
                Refill.greedy(properties.getRefillTokens(),
                        Duration.ofSeconds(properties.getRefillPeriodSeconds())));
        return Bucket.builder().addLimit(limit).build();
    }
}
