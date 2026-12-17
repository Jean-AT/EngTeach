package com.engteach.ai;

public final class EvaluationRubric {

    public static final String SCHEMA_VERSION = "evaluation-result-v1";
    public static final int MIN_SCORE = 0;
    public static final int MAX_SCORE = 5;

    private EvaluationRubric() {}

    public static String scoreMeaning(int score) {
        return switch (score) {
            case 0 -> "not demonstrated";
            case 1 -> "emerging";
            case 2 -> "developing";
            case 3 -> "competent";
            case 4 -> "strong";
            case 5 -> "exceptional";
            default -> throw new IllegalArgumentException("Score must be between 0 and 5");
        };
    }
}
