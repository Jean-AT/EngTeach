package com.engteach.ai;

public interface AiProvider {

    default boolean isConfigured() {
        return true;
    }

    AiProviderHealth checkHealth();

    AiProviderResult complete(AiProviderRequest request);
}
