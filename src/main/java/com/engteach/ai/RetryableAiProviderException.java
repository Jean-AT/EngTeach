package com.engteach.ai;

final class RetryableAiProviderException extends RuntimeException {

    RetryableAiProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
