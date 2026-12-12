package com.engteach.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class MissingProductionConfigurationExceptionTests {

    @Test
    void messageListsMissingVariablesWithoutExposingValues() {
        MissingProductionConfigurationException exception =
                new MissingProductionConfigurationException(List.of("NVIDIA_API_KEY", "DATABASE_PASSWORD"));

        assertThat(exception)
                .hasMessage("Missing required production configuration. Set these server environment "
                        + "variables: NVIDIA_API_KEY, DATABASE_PASSWORD")
                .hasMessageNotContaining("test-nvidia-api-key")
                .hasMessageNotContaining("test-database-password");
        assertThat(exception.getMissingEnvironmentVariables())
                .containsExactly("NVIDIA_API_KEY", "DATABASE_PASSWORD");
    }
}
