package com.engteach.ai;

import java.util.EnumSet;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public final class EvaluationService {

    private final AiProvider provider;
    private final EvaluationPromptTemplate promptTemplate;

    public EvaluationService(AiProvider provider, EvaluationPromptTemplate promptTemplate) {
        this.provider = provider;
        this.promptTemplate = promptTemplate;
    }

    public EvaluationOutcome evaluate(EvaluationRequest request) {
        EvaluationPrompt prompt = promptTemplate.build(request.promptInput());
        EvaluationResult deterministic = DeterministicEvaluator.evaluate(request.answer());
        AiProviderResult providerResult = provider.complete(new AiProviderRequest(
                prompt.version(), prompt.systemInstructions(), prompt.userContent(), request.maxTokens()));
        Set<EvaluationDimension> unavailable = providerResult.content().isBlank()
                ? EnumSet.of(EvaluationDimension.AI_FEEDBACK)
                : EnumSet.noneOf(EvaluationDimension.class);
        return new EvaluationOutcome(
                deterministic,
                EnumSet.complementOf(EnumSet.of(EvaluationDimension.PRONUNCIATION)),
                unavailable,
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
            EvaluationPromptTemplate.EvaluationInput promptInput, String answer, int maxTokens) {}

    public record EvaluationOutcome(
            EvaluationResult result,
            Set<EvaluationDimension> evaluatedDimensions,
            Set<EvaluationDimension> unavailableDimensions,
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
