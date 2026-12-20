package com.engteach.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;

public final class AiEvaluationResponseParser {

    private final ObjectReader reader;

    public AiEvaluationResponseParser(ObjectMapper objectMapper) {
        this.reader = objectMapper
                .readerFor(EvaluationResult.class)
                .with(
                        DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES,
                        DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                        DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }

    public EvaluationResult parse(String response) {
        try {
            EvaluationResult result = reader.readValue(response);
            if (result == null || result.pronunciation().evaluated()) {
                throw new IllegalArgumentException("Cannot score pronunciation from text");
            }
            return result;
        } catch (JsonProcessingException | RuntimeException exception) {
            throw new IllegalArgumentException("AI evaluation response does not match the versioned schema", exception);
        }
    }
}
