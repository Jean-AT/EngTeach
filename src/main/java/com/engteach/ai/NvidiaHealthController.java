package com.engteach.ai;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public final class NvidiaHealthController {

    private final NvidiaProviderClient providerClient;

    public NvidiaHealthController(NvidiaProviderClient providerClient) {
        this.providerClient = providerClient;
    }

    @GetMapping("/ai-health")
    public NvidiaProviderClient.NvidiaHealth health() {
        return providerClient.checkHealth();
    }
}
