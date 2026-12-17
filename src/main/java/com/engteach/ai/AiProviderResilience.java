package com.engteach.ai;

import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

final class AiProviderResilience {

    private final int maxAttempts;
    private final int maxRequestsPerWindow;
    private final Duration window;
    private final Clock clock;
    private final Map<String, AiProviderResult> cache = new HashMap<>();
    private long windowStartedAt;
    private int requestsInWindow;

    AiProviderResilience(int maxAttempts, int maxRequestsPerWindow, Duration window, Clock clock) {
        if (maxAttempts < 1 || maxRequestsPerWindow < 1) {
            throw new IllegalArgumentException("Resilience limits must be positive");
        }
        this.maxAttempts = maxAttempts;
        this.maxRequestsPerWindow = maxRequestsPerWindow;
        this.window = window;
        this.clock = clock;
        this.windowStartedAt = clock.millis();
    }

    synchronized AiProviderResult execute(String idempotencyKey, Supplier<AiProviderResult> operation) {
        if (cache.containsKey(idempotencyKey)) {
            return cache.get(idempotencyKey);
        }
        allowRequest();
        RuntimeException failure = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                AiProviderResult result = operation.get();
                cache.put(idempotencyKey, result);
                return result;
            } catch (RuntimeException exception) {
                failure = exception;
                if (!isTransient(exception) || attempt == maxAttempts) {
                    break;
                }
            }
        }
        throw new RetryableAiProviderException("AI provider request failed after retry policy", failure);
    }

    private void allowRequest() {
        long now = clock.millis();
        if (now - windowStartedAt >= window.toMillis()) {
            windowStartedAt = now;
            requestsInWindow = 0;
        }
        if (requestsInWindow >= maxRequestsPerWindow) {
            throw new AiRateLimitException("AI provider request rate limit exceeded");
        }
        requestsInWindow++;
    }

    private static boolean isTransient(RuntimeException exception) {
        return exception instanceof ResourceAccessException
                || exception instanceof RestClientException
                || exception instanceof RetryableAiProviderException;
    }
}
