package com.engteach.ai;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class DeterministicTextAnalyzer {

    private static final Pattern WORDS = Pattern.compile("[A-Za-z]+(?:'[A-Za-z]+)?");
    private static final List<String> FILLERS = List.of("um", "uh", "like", "basically", "you know");
    private final Thresholds thresholds;

    public DeterministicTextAnalyzer(Thresholds thresholds) {
        this.thresholds = thresholds;
    }

    public TextAnalysis analyze(String answer, List<String> expectedTechnicalTerms) {
        String text = answer == null ? "" : answer.trim();
        List<String> words = WORDS.matcher(text)
                .results()
                .map(match -> match.group().toLowerCase(Locale.ROOT))
                .toList();
        Map<String, Long> counts =
                words.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        Map<String, Integer> repeated = counts.entrySet().stream()
                .filter(entry -> entry.getValue() >= thresholds.repeatedWordMinimum())
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, entry -> entry.getValue().intValue()));
        List<String> fillers =
                FILLERS.stream().filter(text.toLowerCase(Locale.ROOT)::contains).toList();
        List<String> terms = expectedTechnicalTerms == null
                ? List.of()
                : expectedTechnicalTerms.stream()
                        .filter(term -> !term.isBlank()
                                && text.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT)))
                        .toList();
        boolean structured = text.toLowerCase(Locale.ROOT)
                .matches("(?s).*([0-9]+[.)]|[-*•]|firstly|secondly|finally|in conclusion).*\s+.*");
        return new TextAnalysis(
                text.length(),
                words.size(),
                text.isBlank() ? 0 : text.split("[.!?]+\\s*").length,
                repeated,
                fillers,
                structured,
                terms,
                false);
    }

    public record Thresholds(int repeatedWordMinimum) {
        public Thresholds {
            if (repeatedWordMinimum < 2) {
                throw new IllegalArgumentException("repeatedWordMinimum must be at least 2");
            }
        }
    }

    public record TextAnalysis(
            int characterCount,
            int wordCount,
            int sentenceCount,
            Map<String, Integer> repeatedWords,
            List<String> fillerPhrases,
            boolean hasObviousStructure,
            List<String> expectedTermsFound,
            boolean pronunciationEvaluated) {}
}
