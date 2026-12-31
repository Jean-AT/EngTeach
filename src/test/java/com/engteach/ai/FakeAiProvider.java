package com.engteach.ai;

final class FakeAiProvider implements AiProvider {

    private final String response;

    FakeAiProvider(String response) {
        this.response = response;
    }

    @Override
    public AiProviderHealth checkHealth() {
        return new AiProviderHealth("AVAILABLE", "Fake provider is available");
    }

    @Override
    public AiProviderResult complete(AiProviderRequest request) {
        return new AiProviderResult(response + " [" + request.promptVersion() + "]", "fake");
    }
}
