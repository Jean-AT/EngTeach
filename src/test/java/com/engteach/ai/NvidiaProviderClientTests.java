package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.engteach.config.NvidiaProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class NvidiaProviderClientTests {

    @Test
    void chatRequestIncludesModelAndMessagesAndPreservesTheActualReply() {
        RestClient.Builder builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var client = new NvidiaProviderClient(
                builder, new NvidiaProperties("test-key", "https://example.test/v1", "example-model"));
        server.expect(requestTo("https://example.test/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("example-model"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].content").value("My example"))
                .andExpect(jsonPath("$.max_tokens").value(512))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Model content\"}}]}",
                        MediaType.APPLICATION_JSON));
        var reply = client.complete(new AiProviderRequest("evaluation-v1", "Coach", "My example", 512));
        assertThat(reply).isEqualTo(new AiProviderResult("Model content", "example-model"));
        server.verify();
    }

    @Test
    void pilotAndDevelopmentPlaceholdersNeverEnableProviderRequests() {
        for (String key : java.util.List.of("local-placeholder", "replace-with-your-nvidia-api-key")) {
            var client = new NvidiaProviderClient(
                    RestClient.builder(), new NvidiaProperties(key, "https://example.test/v1", "example"));
            assertThat(client.isConfigured()).isFalse();
            assertThat(client.checkHealth().status()).isEqualTo("NOT_CONFIGURED");
        }
    }

    @Test
    void healthReportsMissingConfigurationWithoutCallingProvider() {
        NvidiaProviderClient client = new NvidiaProviderClient(
                RestClient.builder(), new NvidiaProperties("", "https://example.test/v1", "test-model"));

        AiProviderHealth health = client.checkHealth();

        assertThat(health.status()).isEqualTo("NOT_CONFIGURED");
        assertThat(health.message()).doesNotContain("example.test");
    }

    @Test
    void providerReturnsInternalResultTypes() {
        NvidiaProviderClient client = new NvidiaProviderClient(
                RestClient.builder(), new NvidiaProperties("", "https://example.test/v1", "test-model"));

        assertThat(client).isInstanceOf(AiProvider.class);
    }
}
