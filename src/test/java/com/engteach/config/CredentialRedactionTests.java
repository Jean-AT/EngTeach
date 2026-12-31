package com.engteach.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CredentialRedactionTests {

    @Test
    void nvidiaPropertiesDoesNotExposeApiKey() {
        var properties = new NvidiaProperties(
                "test-nvidia-api-key",
                "https://integrate.api.nvidia.com/v1",
                "test-model");

        assertThat(properties.isConfigured()).isTrue();
        assertThat(properties.toString())
                .doesNotContain("test-nvidia-api-key")
                .contains("apiKey=***");
    }

    @Test
    void databasePropertiesDoesNotExposeCredentials() {
        var properties = new DatabaseProperties(
                "jdbc:postgresql://localhost:5432/engteach?password=test-database-password",
                "test-database-username",
                "test-database-password");

        assertThat(properties.isConfigured()).isTrue();
        assertThat(properties.toString())
                .doesNotContain("test-database-password")
                .doesNotContain("test-database-username")
                .contains("url=***")
                .contains("username=***")
                .contains("password=***");
    }

    @Test
    void blankCredentialsAreNotReportedAsConfigured() {
        var nvidiaProperties = new NvidiaProperties(" ", "https://integrate.api.nvidia.com/v1", "test-model");
        var databaseProperties = new DatabaseProperties(
                "jdbc:postgresql://localhost:5432/engteach", "", " ");

        assertThat(nvidiaProperties.isConfigured()).isFalse();
        assertThat(databaseProperties.isConfigured()).isFalse();
    }
}
