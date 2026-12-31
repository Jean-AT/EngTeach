package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.engteach.config.NvidiaProperties;
import java.net.http.HttpTimeoutException;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

@Tag("integration")
@ActiveProfiles("pilot")
@SpringBootTest(properties = "ENGTEACH_IDENTITY_SECRET=pilot-test-secret")
class PilotEvaluationIntegrationTests {

    @MockitoBean
    private NvidiaProviderClient provider;

    @Autowired
    private EvaluationService service;

    @Autowired
    private NvidiaProperties properties;

    @Test
    void pilotWaitsForOneGenerationAndKeepsLocalNotesOnTimeout() {
        when(provider.isConfigured()).thenReturn(true);
        when(provider.complete(any()))
                .thenThrow(new ResourceAccessException("read failed", new HttpTimeoutException("timeout")));
        var input = new EvaluationPromptTemplate.EvaluationInput(
                "TESTING",
                "QA Engineer",
                "easy",
                "What is a unit test?",
                List.of("Give an example"),
                "QA Engineer",
                "junior",
                "B1",
                "I tested the validation rules of a sign-up form.");

        var outcome = service.evaluate(new EvaluationService.EvaluationRequest(
                "pilot-timeout", input, "Give an example", properties.maxTokens()));

        assertThat(properties.readTimeoutMillis()).isEqualTo(45000);
        assertThat(outcome.failure()).isEqualTo(EvaluationFailure.TIMEOUT);
        assertThat(outcome.notes()).isNotNull();
        assertThat(outcome.result()).isNull();
        verify(provider).complete(any());
    }
}
