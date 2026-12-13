package com.engteach.api;

import org.springframework.http.HttpStatus;

public final class DomainConflictException extends ApiException {

    public DomainConflictException(String message) {
        super(HttpStatus.CONFLICT, "DOMAIN_CONFLICT", message);
    }
}
