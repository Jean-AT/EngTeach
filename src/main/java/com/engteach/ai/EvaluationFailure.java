package com.engteach.ai;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/** Safe categories for saved feedback. Provider messages can contain private data. */
public enum EvaluationFailure {
    TIMEOUT,
    AUTHENTICATION,
    ACCESS_DENIED,
    RATE_LIMIT,
    MODEL_UNAVAILABLE,
    INVALID_RESPONSE,
    NETWORK,
    PROVIDER_ERROR;

    static EvaluationFailure classify(Throwable failure) {
        EvaluationFailure fallback = PROVIDER_ERROR;
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException) {
                return TIMEOUT;
            }
            if (cause instanceof RestClientResponseException response) {
                return switch (response.getStatusCode().value()) {
                    case 401 -> AUTHENTICATION;
                    case 403 -> ACCESS_DENIED;
                    case 404 -> MODEL_UNAVAILABLE;
                    case 408, 504 -> TIMEOUT;
                    case 429 -> RATE_LIMIT;
                    default -> PROVIDER_ERROR;
                };
            }
            if (cause instanceof AiRateLimitException) {
                return RATE_LIMIT;
            }
            if (cause instanceof IllegalArgumentException || cause instanceof HttpMessageNotReadableException) {
                return INVALID_RESPONSE;
            }
            if (cause instanceof ResourceAccessException) {
                fallback = NETWORK;
            }
        }
        return fallback;
    }
}
