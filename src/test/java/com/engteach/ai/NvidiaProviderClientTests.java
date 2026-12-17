package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.engteach.config.NvidiaProperties;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class NvidiaProviderClientTests {

    @Test
    void healthReportsMissingConfigurationWithoutCallingProvider() {
        NvidiaProviderClient client = new NvidiaProviderClient(
                RestClient.builder(), new NvidiaProperties("", "https://example.test/v1", "test-model"));

        NvidiaProviderClient.NvidiaHealth health = client.checkHealth();

        assertThat(health.status()).isEqualTo("NOT_CONFIGURED");
        assertThat(health.message()).doesNotContain("example.test");
    }
}
