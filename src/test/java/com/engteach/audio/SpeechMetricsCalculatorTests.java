package com.engteach.audio;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SpeechMetricsCalculatorTests {

    private final SpeechMetricsCalculator calculator = new SpeechMetricsCalculator();

    @Test
    void calculatesRatePausesAndFillersFromRepresentativeFixture() {
        SpeechMetricsCalculator.SpeechMetrics metrics = calculator.calculate(
                "Um, I use caching, like, to reduce latency.", 30_000, List.of(800L, 1_200L));

        assertThat(metrics.wordCount()).isEqualTo(8);
        assertThat(metrics.wordsPerMinute()).isEqualTo(16.0);
        assertThat(metrics.pauseCount()).isEqualTo(2);
        assertThat(metrics.totalPauseMillis()).isEqualTo(2_000);
        assertThat(metrics.longestPauseMillis()).isEqualTo(1_200);
        assertThat(metrics.fillerCounts()).containsEntry("um", 1).containsEntry("like", 1);
        assertThat(metrics.pronunciation().evaluated()).isFalse();
        assertThat(metrics.pronunciation().note()).isEqualTo("Not evaluated");
    }

    @Test
    void doesNotTurnTextIntoAnAccentOrPronunciationScore() {
        SpeechMetricsCalculator.SpeechMetrics metrics = calculator.calculate(
                "A short answer", 10_000, List.of());

        assertThat(metrics.pronunciation().score()).isNull();
        assertThat(metrics.pronunciation().evaluated()).isFalse();
    }

    @Test
    void rejectsInvalidTimingFixtures() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> calculator.calculate("answer", 0, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> calculator.calculate("answer", 1_000, List.of(-1L)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
