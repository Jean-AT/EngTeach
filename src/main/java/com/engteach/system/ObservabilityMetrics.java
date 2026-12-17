package com.engteach.system;

import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public final class ObservabilityMetrics {

    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong requestNanos = new AtomicLong();
    private final AtomicLong evaluationRequests = new AtomicLong();
    private final AtomicLong evaluationNanos = new AtomicLong();

    public void recordRequest(long elapsedNanos) {
        requests.incrementAndGet();
        requestNanos.addAndGet(elapsedNanos);
    }

    public void recordEvaluation(long elapsedNanos) {
        evaluationRequests.incrementAndGet();
        evaluationNanos.addAndGet(elapsedNanos);
    }

    public Snapshot snapshot() {
        return new Snapshot(
                requests.get(), averageMillis(requestNanos.get(), requests.get()),
                evaluationRequests.get(), averageMillis(evaluationNanos.get(), evaluationRequests.get()));
    }

    private static double averageMillis(long nanos, long count) {
        return count == 0 ? 0 : nanos / 1_000_000d / count;
    }

    public record Snapshot(
            long requests, double averageRequestMillis, long evaluations, double averageEvaluationMillis) {}
}
