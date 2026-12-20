package com.engteach.ai;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

final class AiProviderResilience<T> {
    private final int maxAttempts;
    private final int maxRequestsPerWindow;
    private final Duration window;
    private final Clock clock;
    private Map<String, T> cache = new ConcurrentHashMap<>();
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

    T execute(String idempotencyKey, Supplier<T> operation) {
        return currentWindow().computeIfAbsent(idempotencyKey, key -> call(operation));
    }

    private T call(Supplier<T> operation) {
        for (int attempt = 1; ; attempt++) {
            allowRequest();
            try {
                return operation.get();
            } catch (RuntimeException failure) {
                if (attempt == maxAttempts || !isTransient(failure)) {
                    throw new RetryableAiProviderException("AI provider request failed", failure);
                }
                try {
                    Thread.sleep(150L * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new RetryableAiProviderException("AI provider request interrupted", interrupted);
                }
            }
        }
    }

    private synchronized Map<String, T> currentWindow() {
        long now = clock.millis();
        if (now - windowStartedAt >= window.toMillis()) {
            windowStartedAt = now;
            requestsInWindow = 0;
            cache = new ConcurrentHashMap<>();
        }
        return cache;
    }

    private synchronized void allowRequest() {
        if (requestsInWindow >= maxRequestsPerWindow) {
            throw new AiRateLimitException("AI provider request rate limit exceeded");
        }
        requestsInWindow++;
    }

    private static boolean isTransient(RuntimeException exception) {
        return exception instanceof ResourceAccessException
                || exception instanceof HttpServerErrorException
                || exception instanceof RetryableAiProviderException;
    }
}
