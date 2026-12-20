package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AiEvaluationResponseParserTests {

    private final AiEvaluationResponseParser parser = new AiEvaluationResponseParser(new ObjectMapper());

    @Test
    void goldenFixturesCoverRequiredAnswerCategories() throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/fixtures/evaluation-answers.json")) {
            List<Map<String, String>> fixtures = new ObjectMapper().readValue(stream, List.class);
            assertThat(fixtures)
                    .extracting(fixture -> fixture.get("category"))
                    .containsExactlyInAnyOrder("weak", "average", "strong", "off-topic", "empty", "adversarial");
        }
    }

    @Test
    void parsesValidVersionedResultAndRejectsIncompleteResponse() {
        String valid =
                """
                {"schemaVersion":"evaluation-result-v1","grammar":{"value":3,"rationale":"clear"},
                "clarity":{"value":3,"rationale":"clear"},"relevance":{"value":3,"rationale":"clear"},
                "technicalCommunication":{"value":3,"rationale":"clear"},"strengths":["clear"],
                "improvements":["add detail"],"improvedAnswer":"An improved answer.",
                "pronunciation":{"evaluated":false,"score":null,"note":"not evaluated"}}
                """;

        assertThat(parser.parse(valid).schemaVersion()).isEqualTo(EvaluationRubric.SCHEMA_VERSION);
        assertThat(parser.parse(valid.replace("\"score\":null,", ""))
                        .pronunciation()
                        .evaluated())
                .isFalse();
        assertThatThrownBy(() -> parser.parse(valid.replace("\"value\":3,", "")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parser.parse(
                        valid.replace("\"evaluated\":false,\"score\":null", "\"evaluated\":true,\"score\":4")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parser.parse("{\"schemaVersion\":\"evaluation-result-v1\"}"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
