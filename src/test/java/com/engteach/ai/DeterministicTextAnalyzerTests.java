package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class DeterministicTextAnalyzerTests {

    @Test
    void extractsStableTextSignalsWithoutClaimingPronunciation() {
        DeterministicTextAnalyzer analyzer = new DeterministicTextAnalyzer(new DeterministicTextAnalyzer.Thresholds(2));

        DeterministicTextAnalyzer.TextAnalysis analysis = analyzer.analyze(
                "First, I used caching. Basically, caching reduced latency. Finally, I measured latency.",
                List.of("caching", "latency", "database"));

        assertThat(analysis.characterCount()).isPositive();
        assertThat(analysis.wordCount()).isEqualTo(12);
        assertThat(analysis.sentenceCount()).isEqualTo(3);
        assertThat(analysis.repeatedWords()).containsEntry("caching", 2).containsEntry("latency", 2);
        assertThat(analysis.fillerPhrases()).contains("basically");
        assertThat(analysis.hasObviousStructure()).isTrue();
        assertThat(analysis.expectedTermsFound()).containsExactly("caching", "latency");
        assertThat(analysis.pronunciationEvaluated()).isFalse();
    }
}
