package com.engteach.ai;

import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public final class AiUsageMetrics {

    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong failures = new AtomicLong();

    public void record(boolean success) {
        requests.incrementAndGet();
        if (!success) {
            failures.incrementAndGet();
        }
    }

    public UsageSnapshot snapshot() {
        return new UsageSnapshot(requests.get(), failures.get());
    }

    public record UsageSnapshot(long requests, long failures) {}
}
