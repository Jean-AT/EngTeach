package com.engteach.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class AiEvaluationResponseParser {

    private final ObjectMapper objectMapper;

    public AiEvaluationResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public EvaluationResult parse(String response) {
        try {
            return objectMapper.readValue(response, EvaluationResult.class);
        } catch (JsonProcessingException | RuntimeException exception) {
            throw new IllegalArgumentException("AI evaluation response does not match the versioned schema", exception);
        }
    }
}
