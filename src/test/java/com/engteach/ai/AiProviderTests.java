package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AiProviderTests {

    @Test
    void fakeProviderProducesDeterministicInternalResult() {
        AiProvider provider = new FakeAiProvider("feedback");

        AiProviderResult result = provider.complete(new AiProviderRequest("evaluation-v1", "system", "answer", 128));

        assertThat(result).isEqualTo(new AiProviderResult("feedback [evaluation-v1]", "fake"));
    }
}
