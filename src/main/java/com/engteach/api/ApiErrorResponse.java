package com.engteach.api;

import java.util.List;

public record ApiErrorResponse(String code, String message, String path, List<FieldViolation> violations) {

    public ApiErrorResponse {
        violations = List.copyOf(violations);
    }

    public record FieldViolation(String field, String code, String message) {}
}
