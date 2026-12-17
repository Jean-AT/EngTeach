package com.engteach.ai;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public final class AiUsageController {

    private final AiUsageMetrics metrics;

    public AiUsageController(AiUsageMetrics metrics) {
        this.metrics = metrics;
    }

    @GetMapping("/ai-usage")
    public AiUsageMetrics.UsageSnapshot usage() {
        return metrics.snapshot();
    }
}
