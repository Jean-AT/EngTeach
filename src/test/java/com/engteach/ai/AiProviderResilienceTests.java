package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class AiProviderResilienceTests {

    @Test
    void retriesTransientFailuresAndCachesDuplicateRequests() {
        AiProviderResilience resilience = new AiProviderResilience(3, 3, Duration.ofMinutes(1), Clock.systemUTC());
        AtomicInteger calls = new AtomicInteger();

        AiProviderResult first = resilience.execute("same-request", () -> {
            if (calls.incrementAndGet() < 3) {
                throw new ResourceAccessException("timeout");
            }
            return new AiProviderResult("feedback", "fake");
        });
        AiProviderResult duplicate =
                resilience.execute("same-request", () -> new AiProviderResult("different", "fake"));

        assertThat(first).isEqualTo(duplicate);
        assertThat(calls).hasValue(3);
    }

    @Test
    void rateLimitRejectsNewRequestsButAllowsCachedDuplicates() {
        AiProviderResilience resilience = new AiProviderResilience(1, 1, Duration.ofMinutes(1), Clock.systemUTC());
        resilience.execute("first", () -> new AiProviderResult("one", "fake"));

        assertThatThrownBy(() -> resilience.execute("second", () -> new AiProviderResult("two", "fake")))
                .isInstanceOf(AiRateLimitException.class);
        assertThat(resilience
                        .execute("first", () -> new AiProviderResult("different", "fake"))
                        .content())
                .isEqualTo("one");
    }
}
