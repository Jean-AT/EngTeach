package com.engteach.ai;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record EvaluationResult(
        String schemaVersion,
        Score grammar,
        Score clarity,
        Score relevance,
        Score technicalCommunication,
        List<String> strengths,
        List<String> improvements,
        String improvedAnswer,
        Pronunciation pronunciation) {

    public EvaluationResult {
        EvaluationResultValidator.validate(
                schemaVersion,
                grammar,
                clarity,
                relevance,
                technicalCommunication,
                strengths,
                improvements,
                improvedAnswer,
                pronunciation);
    }

    public record Score(@JsonProperty(required = true) int value, String rationale) {}

    public record Pronunciation(@JsonProperty(required = true) boolean evaluated, Integer score, String note) {}
}
