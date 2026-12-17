package com.engteach.audio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TranscriptionServiceTests {

    @Test
    void returnsTranscriptAndConfidenceMetadataFromProvider() {
        TranscriptionProvider fake = request ->
                new TranscriptionProvider.TranscriptionResult("I use Spring", 0.92, true, "fake");

        TranscriptionService.TranscriptionOutcome outcome = new TranscriptionService(fake).transcribe(
                new TranscriptionProvider.TranscriptionRequest(new byte[] {1, 2}, "audio/webm", "en-US"));

        assertThat(outcome.status()).isEqualTo(TranscriptionService.Status.COMPLETE);
        assertThat(outcome.result().transcript()).isEqualTo("I use Spring");
        assertThat(outcome.result().confidence()).isEqualTo(0.92);
        assertThat(outcome.result().confidenceSupported()).isTrue();
        assertThat(outcome.manualTranscriptAllowed()).isTrue();
    }

    @Test
    void providerFailureEnablesManualTranscriptFallback() {
        TranscriptionProvider fake = request -> {
            throw new TranscriptionProviderException("provider timeout");
        };

        TranscriptionService.TranscriptionOutcome outcome = new TranscriptionService(fake).transcribe(
                new TranscriptionProvider.TranscriptionRequest(new byte[] {1}, "audio/wav", "en-US"));

        assertThat(outcome.status()).isEqualTo(TranscriptionService.Status.PROVIDER_UNAVAILABLE);
        assertThat(outcome.result()).isNull();
        assertThat(outcome.failureMessage()).isEqualTo("provider timeout");
        assertThat(outcome.manualTranscriptAllowed()).isTrue();
    }

    @Test
    void defaultsBlankLanguageToEnglish() {
        TranscriptionProvider.TranscriptionRequest request =
                new TranscriptionProvider.TranscriptionRequest(new byte[] {1}, "audio/wav", " ");

        assertThat(request.language()).isEqualTo("en-US");
    }
}
