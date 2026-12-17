package com.engteach.audio;

public interface TranscriptionProvider {

    TranscriptionResult transcribe(TranscriptionRequest request);

    record TranscriptionRequest(byte[] audio, String contentType, String language) {
        public TranscriptionRequest {
            if (audio == null || audio.length == 0) {
                throw new IllegalArgumentException("audio must not be empty");
            }
            if (contentType == null || contentType.isBlank()) {
                throw new IllegalArgumentException("contentType must not be blank");
            }
            language = language == null || language.isBlank() ? "en-US" : language;
        }
    }

    record TranscriptionResult(
            String transcript, Double confidence, boolean confidenceSupported, String provider) {
        public TranscriptionResult {
            if (transcript == null || transcript.isBlank()) {
                throw new IllegalArgumentException("transcript must not be blank");
            }
            if (confidence != null && (confidence < 0 || confidence > 1)) {
                throw new IllegalArgumentException("confidence must be between 0 and 1");
            }
            if (provider == null || provider.isBlank()) {
                throw new IllegalArgumentException("provider must not be blank");
            }
        }
    }
}
