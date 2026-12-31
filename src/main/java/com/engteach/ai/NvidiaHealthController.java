package com.engteach.ai;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public final class NvidiaHealthController {

    private final AiProvider provider;

    public NvidiaHealthController(NvidiaProviderClient provider) {
        this.provider = provider;
    }

    @GetMapping("/ai-health")
    public AiProviderHealth health() {
        return provider.checkHealth();
    }
}
