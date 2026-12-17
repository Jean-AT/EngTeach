package com.engteach.audio;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class SpeechMetricsCalculator {

    private static final Pattern WORDS = Pattern.compile("[A-Za-z]+(?:'[A-Za-z]+)?");
    private static final List<String> FILLERS = List.of("um", "uh", "like", "basically", "you know");

    public SpeechMetrics calculate(String transcript, long durationMillis, List<Long> pauseDurationsMillis) {
        if (durationMillis <= 0) {
            throw new IllegalArgumentException("durationMillis must be positive");
        }
        String text = transcript == null ? "" : transcript.trim();
        String normalized = text.toLowerCase(Locale.ROOT);
        int wordCount = (int) WORDS.matcher(text).results().count();
        Map<String, Integer> fillerCounts = FILLERS.stream()
                .map(filler -> Map.entry(filler, countOccurrences(normalized, filler)))
                .filter(entry -> entry.getValue() > 0)
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
        List<Long> pauses = pauseDurationsMillis == null ? List.of() : List.copyOf(pauseDurationsMillis);
        if (pauses.stream().anyMatch(pause -> pause < 0)) {
            throw new IllegalArgumentException("pause durations must not be negative");
        }
        return new SpeechMetrics(
                wordCount,
                wordCount * 60_000.0 / durationMillis,
                pauses.size(),
                pauses.stream().mapToLong(Long::longValue).sum(),
                pauses.stream().mapToLong(Long::longValue).max().orElse(0),
                fillerCounts,
                PronunciationSignal.notEvaluated());
    }

    private static int countOccurrences(String text, String phrase) {
        int count = 0;
        int start = 0;
        while ((start = text.indexOf(phrase, start)) >= 0) {
            count++;
            start += phrase.length();
        }
        return count;
    }

    public record SpeechMetrics(
            int wordCount,
            double wordsPerMinute,
            int pauseCount,
            long totalPauseMillis,
            long longestPauseMillis,
            Map<String, Integer> fillerCounts,
            PronunciationSignal pronunciation) {}

    public record PronunciationSignal(boolean evaluated, Integer score, String note) {
        static PronunciationSignal notEvaluated() {
            return new PronunciationSignal(false, null, "Not evaluated");
        }
    }
}
