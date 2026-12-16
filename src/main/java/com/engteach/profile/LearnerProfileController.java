package com.engteach.profile;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learner/profile")
public final class LearnerProfileController {

    private final LearnerProfileService service;

    public LearnerProfileController(LearnerProfileService service) {
        this.service = service;
    }

    @GetMapping
    public LearnerProfile get(Authentication authentication) {
        return service.get(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LearnerProfile create(Authentication authentication, @Valid @RequestBody LearnerProfileRequest request) {
        return service.create(authentication.getName(), request);
    }

    @PutMapping
    public LearnerProfile update(Authentication authentication, @Valid @RequestBody LearnerProfileRequest request) {
        return service.update(authentication.getName(), request);
    }
}
