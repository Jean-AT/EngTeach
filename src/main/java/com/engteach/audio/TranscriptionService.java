package com.engteach.audio;

public final class TranscriptionService {

    private final TranscriptionProvider provider;

    public TranscriptionService(TranscriptionProvider provider) {
        this.provider = provider;
    }

    public TranscriptionOutcome transcribe(TranscriptionProvider.TranscriptionRequest request) {
        try {
            return TranscriptionOutcome.success(provider.transcribe(request));
        } catch (RuntimeException exception) {
            return TranscriptionOutcome.manualFallback(exception.getMessage());
        }
    }

    public record TranscriptionOutcome(
            Status status,
            TranscriptionProvider.TranscriptionResult result,
            String failureMessage,
            boolean manualTranscriptAllowed) {

        static TranscriptionOutcome success(TranscriptionProvider.TranscriptionResult result) {
            return new TranscriptionOutcome(Status.COMPLETE, result, null, true);
        }

        static TranscriptionOutcome manualFallback(String message) {
            return new TranscriptionOutcome(Status.PROVIDER_UNAVAILABLE, null, message, true);
        }
    }

    public enum Status {
        COMPLETE,
        PROVIDER_UNAVAILABLE
    }
}
