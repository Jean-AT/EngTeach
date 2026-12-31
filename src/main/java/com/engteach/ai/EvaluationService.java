package com.engteach.ai;

import com.engteach.system.ObservabilityMetrics;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public final class EvaluationService {
    private final AiProvider provider;
    private final EvaluationPromptTemplate promptTemplate;
    private final AiUsageMetrics usageMetrics;
    private final ObservabilityMetrics observabilityMetrics;
    private final AiEvaluationResponseParser parser;
    private final AiProviderResilience<ModelFeedback> resilience;

    private record ModelFeedback(EvaluationResult result, String model) {}

    public EvaluationService(
            AiProvider provider,
            EvaluationPromptTemplate promptTemplate,
            AiUsageMetrics usageMetrics,
            ObservabilityMetrics observabilityMetrics,
            ObjectMapper mapper,
            @Value("${engteach.nvidia.max-attempts:2}") int maxAttempts) {
        this.provider = provider;
        this.promptTemplate = promptTemplate;
        this.usageMetrics = usageMetrics;
        this.observabilityMetrics = observabilityMetrics;
        this.parser = new AiEvaluationResponseParser(mapper);
        this.resilience = new AiProviderResilience<>(maxAttempts, 30, Duration.ofMinutes(1), Clock.systemUTC());
    }

    public EvaluationOutcome evaluate(EvaluationRequest request) {
        long started = System.nanoTime();
        try {
            PracticeNotes notes = PracticeNotes.analyze(request.promptInput(), request.answerGuidance());
            if (!provider.isConfigured()) {
                return local(notes, EvaluationStatus.AI_NOT_CONFIGURED, null);
            }
            EvaluationPrompt prompt = promptTemplate.build(request.promptInput());
            try {
                ModelFeedback completion = resilience.execute(request.attemptId() + "/" + prompt.version(), () -> {
                    AiProviderResult response = provider.complete(new AiProviderRequest(
                            prompt.version(), prompt.systemInstructions(), prompt.userContent(), request.maxTokens()));
                    return new ModelFeedback(parser.parse(response.content()), response.provider());
                });
                usageMetrics.record(true);
                return new EvaluationOutcome(
                        notes,
                        completion.result(),
                        EnumSet.complementOf(EnumSet.of(EvaluationDimension.PRONUNCIATION)),
                        EnumSet.of(EvaluationDimension.PRONUNCIATION),
                        EvaluationStatus.COMPLETE,
                        null,
                        new EvaluationTrace(EvaluationRubric.SCHEMA_VERSION, prompt.version(), completion.model()));
            } catch (RetryableAiProviderException | AiRateLimitException failure) {
                usageMetrics.record(false);
                return local(notes, EvaluationStatus.RETRYABLE_AI_UNAVAILABLE, EvaluationFailure.classify(failure));
            }
        } finally {
            observabilityMetrics.recordEvaluation(System.nanoTime() - started);
        }
    }

    private static EvaluationOutcome local(PracticeNotes notes, EvaluationStatus status, EvaluationFailure failure) {
        return new EvaluationOutcome(
                notes,
                null,
                EnumSet.of(EvaluationDimension.TEXT_SIGNALS),
                EnumSet.complementOf(EnumSet.of(EvaluationDimension.TEXT_SIGNALS)),
                status,
                failure,
                new EvaluationTrace(EvaluationRubric.SCHEMA_VERSION, EvaluationPromptTemplate.VERSION, null));
    }

    public enum EvaluationDimension {
        TEXT_SIGNALS,
        GRAMMAR,
        CLARITY,
        RELEVANCE,
        TECHNICAL_COMMUNICATION,
        PRONUNCIATION,
        AI_FEEDBACK
    }

    public record EvaluationRequest(
            String attemptId,
            EvaluationPromptTemplate.EvaluationInput promptInput,
            String answerGuidance,
            int maxTokens) {}

    public enum EvaluationStatus {
        COMPLETE,
        AI_NOT_CONFIGURED,
        RETRYABLE_AI_UNAVAILABLE
    }

    public record EvaluationOutcome(
            PracticeNotes notes,
            EvaluationResult result,
            Set<EvaluationDimension> evaluatedDimensions,
            Set<EvaluationDimension> unavailableDimensions,
            EvaluationStatus status,
            EvaluationFailure failure,
            EvaluationTrace trace) {}

    public record EvaluationTrace(String rubricVersion, String promptVersion, String modelVersion) {}
}
