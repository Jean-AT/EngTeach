package com.engteach.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "engteach.nvidia")
public record NvidiaProperties(String apiKey, String baseUrl, String model) {

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public String toString() {
        return "NvidiaProperties[apiKey=***, baseUrl=" + baseUrl + ", model=" + model + "]";
    }
}
