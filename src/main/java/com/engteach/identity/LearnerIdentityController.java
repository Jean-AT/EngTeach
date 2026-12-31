package com.engteach.identity;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learner")
public final class LearnerIdentityController {

    @GetMapping("/me")
    public LearnerIdentityResponse currentLearner(Authentication authentication) {
        return new LearnerIdentityResponse(authentication.getName());
    }

    public record LearnerIdentityResponse(String learnerId) {}
}
