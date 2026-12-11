package com.xtemplatex.configuration;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.xtemplatex.configuration.ratelimit.RateLimitProperties;
import com.xtemplatex.configuration.ratelimit.RateLimitStore;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Pattern;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitingFilter.class);
    private static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";
    private static final Pattern IP_LITERAL = Pattern.compile("^[0-9a-fA-F:.]+$");
    private static final String TOO_MANY_REQUESTS_BODY =
            "{\"error\": \"Too many requests. Please try again later.\"}";

    private final RateLimitStore rateLimitStore;
    private final RateLimitProperties properties;
    private final Cache<String, Boolean> rejectionLogCache;

    public RateLimitingFilter(RateLimitStore rateLimitStore, RateLimitProperties properties) {
        this.rateLimitStore = rateLimitStore;
        this.properties = properties;
        this.rejectionLogCache = Caffeine.newBuilder()
                .maximumSize(properties.getCacheMaxSize())
                .expireAfterWrite(Duration.ofMinutes(1))
                .build();
        log.info("Rate limiting enabled: capacity={} refill={} token(s) every {}s, trustProxy={}",
                properties.getCapacity(), properties.getRefillTokens(),
                properties.getRefillPeriodSeconds(), properties.isTrustProxy());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String clientIp = resolveClientIp(request);
        Bucket bucket = rateLimitStore.resolveBucket(clientIp);

        if (bucket.tryConsume(1)) {
            setRateLimitHeaders(response, bucket.getAvailableTokens());
            filterChain.doFilter(request, response);
        } else {
            reject(response, request, clientIp);
        }
    }

    private void reject(HttpServletResponse response, HttpServletRequest request, String clientIp)
            throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", Long.toString(properties.getRefillPeriodSeconds()));
        setRateLimitHeaders(response, 0);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(TOO_MANY_REQUESTS_BODY);
        logRejection(clientIp, request);
    }

    private void setRateLimitHeaders(HttpServletResponse response, long remaining) {
        response.setHeader("X-RateLimit-Limit", Long.toString(properties.getCapacity()));
        response.setHeader("X-RateLimit-Remaining", Long.toString(Math.max(0, remaining)));
    }

    private void logRejection(String clientIp, HttpServletRequest request) {
        String message = "Rate limit exceeded for client {} on {} {}";
        if (rejectionLogCache.asMap().putIfAbsent(clientIp, Boolean.TRUE) == null) {
            log.warn(message, clientIp, request.getMethod(), request.getRequestURI());
        } else {
            log.debug(message, clientIp, request.getMethod(), request.getRequestURI());
        }
    }

    /**
     * By default only the direct peer address is used, which cannot be spoofed by the client.
     * {@code X-Forwarded-For} is honored only when {@code application.rate-limit.trust-proxy=true},
     * i.e. when this application sits behind a trusted reverse proxy. In that case the first
     * non-empty entry is the original client: {@code X-Forwarded-For: client, proxy1, proxy2}.
     */
    private String resolveClientIp(HttpServletRequest request) {
        if (properties.isTrustProxy()) {
            String forwardedFor = request.getHeader(FORWARDED_FOR_HEADER);
            if (forwardedFor != null && !forwardedFor.isBlank()) {
                String candidate = normalizeIp(forwardedFor.split(",")[0]);
                if (isIpLiteral(candidate)) {
                    return candidate;
                }
            }
        }
        return request.getRemoteAddr();
    }

    private String normalizeIp(String value) {
        String candidate = value.trim();
        if (candidate.startsWith("[") && candidate.endsWith("]")) {
            candidate = candidate.substring(1, candidate.length() - 1);
        }
        return candidate;
    }

    private boolean isIpLiteral(String value) {
        return value != null
                && !value.isEmpty()
                && IP_LITERAL.matcher(value).matches()
                && (value.indexOf('.') >= 0 || value.indexOf(':') >= 0);
    }
}
