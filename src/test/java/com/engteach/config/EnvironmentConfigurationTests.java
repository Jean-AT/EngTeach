package com.engteach.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EnvironmentConfigurationTests {

    private static final Path EXAMPLE_ENVIRONMENT = Path.of(".env.example");
    private static final Path APPLICATION_CONFIGURATION = Path.of("src/main/resources/application.yaml");
    private static final List<String> CREDENTIAL_VARIABLES = List.of(
            "NVIDIA_API_KEY",
            "DATABASE_USERNAME",
            "DATABASE_PASSWORD");

    @Test
    void developmentExampleConfigurationContainsPlaceholdersOnly() throws IOException {
        Map<String, String> example = readEnvironmentFile(EXAMPLE_ENVIRONMENT);

        assertThat(example).containsKeys(
                "NVIDIA_API_KEY",
                "NVIDIA_BASE_URL",
                "NVIDIA_MODEL",
                "DATABASE_URL",
                "DATABASE_USERNAME",
                "DATABASE_PASSWORD");
        assertThat(CREDENTIAL_VARIABLES)
                .allSatisfy(variable -> assertThat(example.get(variable))
                        .as("%s must be a placeholder", variable)
                        .startsWith("replace-with-"));
        assertThat(Files.readString(EXAMPLE_ENVIRONMENT))
                .doesNotContain("nvapi-")
                .doesNotContain("sk-");
    }

    @Test
    void applicationConfigurationReadsCredentialsFromEnvironmentVariables() throws IOException {
        String configuration = Files.readString(APPLICATION_CONFIGURATION);

        assertThat(configuration)
                .contains("api-key: ${NVIDIA_API_KEY:}")
                .contains("url: ${DATABASE_URL:}")
                .contains("username: ${DATABASE_USERNAME:}")
                .contains("password: ${DATABASE_PASSWORD:}");
    }

    @Test
    void localEnvironmentFileIsIgnoredByGit() throws IOException {
        assertThat(Files.readString(Path.of(".gitignore")))
                .contains(".env")
                .doesNotContain("!.env");
    }

    private static Map<String, String> readEnvironmentFile(Path path) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : Files.readAllLines(path)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            int separator = trimmed.indexOf('=');
            assertThat(separator).as("Malformed environment entry: %s", line).isPositive();
            values.put(trimmed.substring(0, separator), trimmed.substring(separator + 1));
        }
        return values;
    }
}
