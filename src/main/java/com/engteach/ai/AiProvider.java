package com.engteach.ai;

public interface AiProvider {

    AiProviderHealth checkHealth();

    AiProviderResult complete(AiProviderRequest request);
}
