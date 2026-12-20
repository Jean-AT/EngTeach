package com.engteach.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

@ConfigurationProperties(prefix = "engteach.nvidia")
public record NvidiaProperties(
        String apiKey, String baseUrl, String model, int connectTimeoutMillis, int readTimeoutMillis, int maxTokens) {

    @ConstructorBinding
    public NvidiaProperties {
        // Configuration binding uses the full production configuration shape.
    }

    public NvidiaProperties(String apiKey, String baseUrl, String model) {
        this(apiKey, baseUrl, model, 3000, 30000, 512);
    }

    public boolean isConfigured() {
        return apiKey != null
                && !apiKey.isBlank()
                && !apiKey.equals("local-placeholder")
                && !apiKey.equals("replace-with-your-nvidia-api-key");
    }

    @Override
    public String toString() {
        return "NvidiaProperties[apiKey=***, baseUrl=" + baseUrl + ", model=" + model + "]";
    }
}
