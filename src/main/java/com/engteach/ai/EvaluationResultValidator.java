package com.engteach.ai;

import java.util.List;

final class EvaluationResultValidator {

    private EvaluationResultValidator() {}

    static void validate(
            String schemaVersion,
            EvaluationResult.Score grammar,
            EvaluationResult.Score clarity,
            EvaluationResult.Score relevance,
            EvaluationResult.Score technicalCommunication,
            List<String> strengths,
            List<String> improvements,
            String improvedAnswer,
            EvaluationResult.Pronunciation pronunciation) {
        requireText(schemaVersion, "schemaVersion");
        if (!EvaluationRubric.SCHEMA_VERSION.equals(schemaVersion)) {
            throw new IllegalArgumentException("Unsupported evaluation schema version");
        }
        validateScore(grammar, "grammar");
        validateScore(clarity, "clarity");
        validateScore(relevance, "relevance");
        validateScore(technicalCommunication, "technicalCommunication");
        validateTextList(strengths, "strengths");
        validateTextList(improvements, "improvements");
        requireText(improvedAnswer, "improvedAnswer");
        if (pronunciation == null) {
            throw new IllegalArgumentException("pronunciation is required");
        }
        if (pronunciation.evaluated() && pronunciation.score() == null) {
            throw new IllegalArgumentException("Evaluated pronunciation requires a score");
        }
        if (!pronunciation.evaluated() && pronunciation.score() != null) {
            throw new IllegalArgumentException("Unevaluated pronunciation cannot have a score");
        }
        if (pronunciation.score() != null && !validScore(pronunciation.score())) {
            throw new IllegalArgumentException("pronunciation score must be between 0 and 5");
        }
        requireText(pronunciation.note(), "pronunciation.note");
    }

    private static void validateScore(EvaluationResult.Score score, String name) {
        if (score == null || !validScore(score.value())) {
            throw new IllegalArgumentException(name + " score must be between 0 and 5");
        }
        requireText(score.rationale(), name + ".rationale");
    }

    private static boolean validScore(int score) {
        return score >= EvaluationRubric.MIN_SCORE && score <= EvaluationRubric.MAX_SCORE;
    }

    private static void validateTextList(List<String> values, String name) {
        if (values == null || values.isEmpty() || values.stream().anyMatch(value -> value == null || value.isBlank())) {
            throw new IllegalArgumentException(name + " must contain at least one non-blank item");
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
