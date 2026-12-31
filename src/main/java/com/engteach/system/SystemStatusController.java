package com.engteach.system;

import com.engteach.config.DatabaseProperties;
import com.engteach.config.NvidiaProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public final class SystemStatusController {

    private final String applicationName;
    private final NvidiaProperties nvidiaProperties;
    private final DatabaseProperties databaseProperties;

    public SystemStatusController(
            @Value("${spring.application.name}") String applicationName,
            NvidiaProperties nvidiaProperties,
            DatabaseProperties databaseProperties) {
        this.applicationName = applicationName;
        this.nvidiaProperties = nvidiaProperties;
        this.databaseProperties = databaseProperties;
    }

    @GetMapping("/status")
    public SystemStatus status() {
        return new SystemStatus(
                applicationName,
                nvidiaProperties.isConfigured(),
                databaseProperties.isConfigured(),
                nvidiaProperties.model());
    }
}
