package com.engteach.ai;

import com.engteach.system.ObservabilityMetrics;
import java.time.Clock;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public final class EvaluationService {

    private final AiProvider provider;
    private final EvaluationPromptTemplate promptTemplate;
    private final AiUsageMetrics usageMetrics;
    private final ObservabilityMetrics observabilityMetrics;
    private final AiProviderResilience resilience =
            new AiProviderResilience(3, 30, Duration.ofMinutes(1), Clock.systemUTC());

    public EvaluationService(AiProvider provider, EvaluationPromptTemplate promptTemplate) {
        this(provider, promptTemplate, new AiUsageMetrics());
    }

    public EvaluationService(
            AiProvider provider, EvaluationPromptTemplate promptTemplate, AiUsageMetrics usageMetrics) {
        this(provider, promptTemplate, usageMetrics, new ObservabilityMetrics());
    }

    @Autowired
    public EvaluationService(
            AiProvider provider,
            EvaluationPromptTemplate promptTemplate,
            AiUsageMetrics usageMetrics,
            ObservabilityMetrics observabilityMetrics) {
        this.provider = provider;
        this.promptTemplate = promptTemplate;
        this.usageMetrics = usageMetrics;
        this.observabilityMetrics = observabilityMetrics;
    }

    public EvaluationOutcome evaluate(EvaluationRequest request) {
        long started = System.nanoTime();
        EvaluationPrompt prompt = promptTemplate.build(request.promptInput());
        EvaluationResult deterministic = DeterministicEvaluator.evaluate(request.answer());
        AiProviderResult providerResult;
        EvaluationStatus status = EvaluationStatus.COMPLETE;
        try {
            providerResult = resilience.execute(
                    request.idempotencyKey(),
                    () -> provider.complete(new AiProviderRequest(
                            prompt.version(), prompt.systemInstructions(), prompt.userContent(), request.maxTokens())));
        } catch (RetryableAiProviderException | AiRateLimitException exception) {
            providerResult = new AiProviderResult("", "unavailable");
            status = EvaluationStatus.RETRYABLE_AI_UNAVAILABLE;
        }
        usageMetrics.record(status == EvaluationStatus.COMPLETE);
        observabilityMetrics.recordEvaluation(System.nanoTime() - started);
        Set<EvaluationDimension> unavailable = providerResult.content().isBlank()
                ? EnumSet.of(EvaluationDimension.AI_FEEDBACK)
                : EnumSet.noneOf(EvaluationDimension.class);
        return new EvaluationOutcome(
                deterministic,
                EnumSet.complementOf(EnumSet.of(EvaluationDimension.PRONUNCIATION)),
                unavailable,
                status,
                new EvaluationTrace(EvaluationRubric.SCHEMA_VERSION, prompt.version(), providerResult.provider()));
    }

    public enum EvaluationDimension {
        GRAMMAR,
        CLARITY,
        RELEVANCE,
        TECHNICAL_COMMUNICATION,
        PRONUNCIATION,
        AI_FEEDBACK
    }

    public record EvaluationRequest(
            EvaluationPromptTemplate.EvaluationInput promptInput, String answer, int maxTokens) {

        public String idempotencyKey() {
            return promptInput.questionPrompt() + "\u0000" + answer;
        }
    }

    public enum EvaluationStatus {
        COMPLETE,
        RETRYABLE_AI_UNAVAILABLE
    }

    public record EvaluationOutcome(
            EvaluationResult result,
            Set<EvaluationDimension> evaluatedDimensions,
            Set<EvaluationDimension> unavailableDimensions,
            EvaluationStatus status,
            EvaluationTrace trace) {}

    public record EvaluationTrace(String rubricVersion, String promptVersion, String modelVersion) {}

    private static final class DeterministicEvaluator {

        private DeterministicEvaluator() {}

        static EvaluationResult evaluate(String answer) {
            int score = answer == null || answer.isBlank()
                    ? 0
                    : Math.min(5, Math.max(1, answer.trim().length() / 40));
            String rationale =
                    score == 0 ? "No answer was provided" : "Deterministic baseline based on answer completeness";
            return new EvaluationResult(
                    EvaluationRubric.SCHEMA_VERSION,
                    new EvaluationResult.Score(score, rationale),
                    new EvaluationResult.Score(score, rationale),
                    new EvaluationResult.Score(score, rationale),
                    new EvaluationResult.Score(score, rationale),
                    score == 0 ? java.util.List.of("No answer to assess") : java.util.List.of("Answer was submitted"),
                    java.util.List.of("Review the answer with the available AI feedback"),
                    answer == null || answer.isBlank() ? "Provide a complete answer." : answer,
                    new EvaluationResult.Pronunciation(
                            false, null, "Pronunciation is not evaluated for typed answers"));
        }
    }
}
