package com.engteach.session;

import com.engteach.ai.EvaluationPromptTemplate;
import com.engteach.ai.EvaluationService;
import com.engteach.api.ResourceNotFoundException;
import com.engteach.config.NvidiaProperties;
import com.engteach.profile.LearnerProfileRepository;
import com.engteach.question.QuestionRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

@Service
public final class PracticeFeedbackService {
    private final PracticeAttemptRepository attempts;
    private final QuestionRepository questions;
    private final LearnerProfileRepository profiles;
    private final EvaluationService evaluations;
    private final NvidiaProperties provider;
    private final ObjectMapper json;

    public PracticeFeedbackService(
            PracticeAttemptRepository attempts,
            QuestionRepository questions,
            LearnerProfileRepository profiles,
            EvaluationService evaluations,
            NvidiaProperties provider,
            ObjectMapper json) {
        this.attempts = attempts;
        this.questions = questions;
        this.profiles = profiles;
        this.evaluations = evaluations;
        this.provider = provider;
        this.json = json;
    }

    public PracticeAttempt get(String learnerId, String sessionId) {
        return attempts.findBySessionAndLearner(sessionId, learnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Submitted answer was not found"));
    }

    public PracticeAttempt evaluate(String learnerId, String sessionId, boolean retryAi) {
        PracticeAttempt attempt = get(learnerId, sessionId);
        if (attempt.evaluationResultJson() != null && !(retryAi && canRetry(attempt))) {
            return attempt;
        }
        var question = questions
                .findActiveById(attempt.questionId())
                .orElseThrow(() -> new ResourceNotFoundException("This question is no longer available"));
        var profile = profiles.findByLearnerId(learnerId);
        var input = new EvaluationPromptTemplate.EvaluationInput(
                question.category().name(),
                question.role().name(),
                question.difficulty().name(),
                question.prompt(),
                question.expectedCompetencies(),
                profile.map(p -> p.careerRole().name()).orElse(question.role().name()),
                profile.map(p -> p.seniority().name())
                        .orElse(question.seniority().name()),
                profile.map(p -> p.englishLevel().name()).orElse("unspecified"),
                attempt.answerText());
        var outcome = evaluations.evaluate(new EvaluationService.EvaluationRequest(
                attempt.attemptId(), input, question.answerGuidance(), provider.maxTokens()));
        return attempts.saveFeedback(attempt, json.valueToTree(outcome).toString());
    }

    private boolean canRetry(PracticeAttempt attempt) {
        try {
            String status =
                    json.readTree(attempt.evaluationResultJson()).path("status").asText();
            return status.equals("RETRYABLE_AI_UNAVAILABLE")
                    || (status.equals("AI_NOT_CONFIGURED") && provider.isConfigured());
        } catch (JsonProcessingException invalid) {
            return false;
        }
    }
}
