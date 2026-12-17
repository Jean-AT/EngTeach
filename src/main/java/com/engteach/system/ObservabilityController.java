package com.engteach.system;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public final class ObservabilityController {

    private final ObservabilityMetrics metrics;

    public ObservabilityController(ObservabilityMetrics metrics) {
        this.metrics = metrics;
    }

    @GetMapping("/observability")
    public ObservabilityMetrics.Snapshot metrics() {
        return metrics.snapshot();
    }
}
