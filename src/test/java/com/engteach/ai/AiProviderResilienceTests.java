package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

class AiProviderResilienceTests {

    @Test
    void invalidCredentialsAreNotRetried() {
        var resilience = new AiProviderResilience<AiProviderResult>(3, 3, Duration.ofMinutes(1), Clock.systemUTC());
        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> resilience.execute("test", () -> {
                    calls.incrementAndGet();
                    throw new HttpClientErrorException(HttpStatus.UNAUTHORIZED);
                }))
                .isInstanceOf(RetryableAiProviderException.class);
        assertThat(calls).hasValue(1);
    }

    @Test
    void retriesTransientFailuresAndCachesDuplicateRequests() {
        var resilience = new AiProviderResilience<AiProviderResult>(3, 3, Duration.ofMinutes(1), Clock.systemUTC());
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
        var resilience = new AiProviderResilience<AiProviderResult>(1, 1, Duration.ofMinutes(1), Clock.systemUTC());
        resilience.execute("first", () -> new AiProviderResult("one", "fake"));

        assertThatThrownBy(() -> resilience.execute("second", () -> new AiProviderResult("two", "fake")))
                .isInstanceOf(AiRateLimitException.class);
        assertThat(resilience
                        .execute("first", () -> new AiProviderResult("different", "fake"))
                        .content())
                .isEqualTo("one");
    }
}
