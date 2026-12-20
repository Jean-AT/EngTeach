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
                FILLERS.stream().filter(phrase -> includes(text, phrase)).toList();
        List<String> terms = expectedTechnicalTerms == null
                ? List.of()
                : expectedTechnicalTerms.stream()
                        .filter(term -> !term.isBlank() && includes(text, term))
                        .toList();
        boolean structured = Pattern.compile(
                        "(?im)^\\s*(?:[0-9]+[.)]|[-*•])\\s+|\\b(first(ly)?|second(ly)?|next|then|finally|in conclusion|as a result)\\b")
                .matcher(text)
                .find();
        return new TextAnalysis(
                text.length(),
                words.size(),
                (int) Pattern.compile("[^.!?\\s][^.!?]*(?:[.!?]+|$)")
                        .matcher(text)
                        .results()
                        .count(),
                repeated,
                fillers,
                structured,
                terms,
                false);
    }

    private static boolean includes(String text, String phrase) {
        return Pattern.compile("(?i)(?<!\\w)" + Pattern.quote(phrase) + "(?!\\w)")
                .matcher(text)
                .find();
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
