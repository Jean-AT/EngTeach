package com.engteach.session;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sessions")
public final class PracticeSessionController {

    private final PracticeSessionService service;
    private final PracticeFeedbackService feedback;

    public PracticeSessionController(PracticeSessionService service, PracticeFeedbackService feedback) {
        this.service = service;
        this.feedback = feedback;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PracticeSession create(Authentication authentication, @Valid @RequestBody PracticeSessionRequest request) {
        return service.create(authentication.getName(), request.questionId(), request.practiceMode());
    }

    @GetMapping("/{sessionId}")
    public PracticeSession get(Authentication authentication, @PathVariable String sessionId) {
        return service.get(authentication.getName(), sessionId);
    }

    @PostMapping("/{sessionId}/complete")
    public PracticeSession complete(Authentication authentication, @PathVariable String sessionId) {
        return service.complete(authentication.getName(), sessionId);
    }

    @PostMapping("/{sessionId}/abandon")
    public PracticeSession abandon(Authentication authentication, @PathVariable String sessionId) {
        return service.abandon(authentication.getName(), sessionId);
    }

    @PostMapping("/{sessionId}/retries")
    @ResponseStatus(HttpStatus.CREATED)
    public PracticeSession retry(Authentication authentication, @PathVariable String sessionId) {
        return service.retry(authentication.getName(), sessionId);
    }

    @PostMapping("/{sessionId}/answers")
    public PracticeAttempt submitAnswer(
            Authentication authentication, @PathVariable String sessionId, @Valid @RequestBody AnswerRequest request) {
        return service.submitAnswer(authentication.getName(), sessionId, request);
    }

    @GetMapping("/{sessionId}/feedback")
    public ResponseEntity<PracticeAttempt> getFeedback(Authentication authentication, @PathVariable String sessionId) {
        PracticeAttempt attempt = feedback.get(authentication.getName(), sessionId);
        return ResponseEntity.status("PENDING".equals(attempt.evaluationStatus()) ? HttpStatus.ACCEPTED : HttpStatus.OK)
                .body(attempt);
    }

    @PostMapping("/{sessionId}/feedback")
    public PracticeAttempt feedback(
            Authentication authentication,
            @PathVariable String sessionId,
            @RequestParam(defaultValue = "false") boolean retryAi) {
        return feedback.evaluate(authentication.getName(), sessionId, retryAi);
    }

    @GetMapping("/history")
    public List<PracticeAttempt> history(Authentication authentication) {
        return service.history(authentication.getName());
    }

    @GetMapping("/{sessionId}/history")
    public List<PracticeAttempt> history(Authentication authentication, @PathVariable String sessionId) {
        return service.history(authentication.getName(), sessionId);
    }
}
