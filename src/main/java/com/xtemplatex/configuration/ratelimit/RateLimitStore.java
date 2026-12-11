package com.xtemplatex.configuration.ratelimit;

import io.github.bucket4j.Bucket;

/**
 * Abstraction over the bucket storage backend.
 *
 * <p>The current implementation is in-memory and single-node. To scale horizontally,
 * provide an alternative implementation backed by a distributed store (for example
 * Redis with Bucket4j's Redis integration) and expose it as the primary bean.</p>
 */
public interface RateLimitStore {

    Bucket resolveBucket(String key);
}
