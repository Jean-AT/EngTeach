package com.engteach.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Tag("integration")
class ProductionConfigurationValidatorIntegrationTests {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(ProductionConfiguration.class)
            .withInitializer(context -> context.getEnvironment().setActiveProfiles("prod"));

    @Test
    void productionStartupFailsWhenRequiredConfigurationIsMissing() {
        contextRunner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .hasRootCauseInstanceOf(MissingProductionConfigurationException.class)
                    .hasRootCauseMessage("Missing required production configuration. Set these server "
                            + "environment variables: NVIDIA_API_KEY, DATABASE_URL, DATABASE_USERNAME, "
                            + "DATABASE_PASSWORD, ENGTEACH_IDENTITY_SECRET");
        });
    }

    @Test
    void productionStartupSucceedsWhenRequiredConfigurationIsPresent() {
        contextRunner
                .withPropertyValues(
                        "engteach.nvidia.api-key=test-nvidia-api-key",
                        "engteach.database.url=jdbc:postgresql://localhost:5432/engteach",
                        "engteach.database.username=test-database-username",
                        "engteach.database.password=test-database-password",
                        "engteach.identity.secret=test-identity-secret")
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties({NvidiaProperties.class, DatabaseProperties.class, IdentityProperties.class})
    @Import(ProductionConfigurationValidator.class)
    static class ProductionConfiguration {}
}
