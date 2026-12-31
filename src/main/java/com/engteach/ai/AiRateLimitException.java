package com.engteach.ai;

final class AiRateLimitException extends RuntimeException {

    AiRateLimitException(String message) {
        super(message);
    }
}
