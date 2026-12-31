package com.engteach.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MvpClientApiContractDocumentationTests {

    private static final Path CONTRACT = Path.of("docs/mvp-client-api-contract.md");

    @Test
    void contractDocumentsClientTechnologyDeploymentAndSecretBoundary() throws IOException {
        String document = Files.readString(CONTRACT);

        assertThat(document)
                .contains("React + TypeScript")
                .contains("Vite")
                .contains("static site on Render")
                .contains("must never contain")
                .contains("ENGTEACH_IDENTITY_SECRET");
    }

    @Test
    void contractCoversTheMvpPracticeJourneyAndClientStates() throws IOException {
        String document = Files.readString(CONTRACT);

        assertThat(document)
                .contains("Onboarding")
                .contains("Questions")
                .contains("Sessions")
                .contains("Answers")
                .contains("Feedback")
                .contains("Retries")
                .contains("Loading")
                .contains("Empty")
                .contains("Validation")
                .contains("Failure")
                .contains("/api/v1/learner/profile")
                .contains("/api/v1/questions")
                .contains("/api/v1/sessions")
                .contains("/feedback")
                .contains("/retries");
    }
}
