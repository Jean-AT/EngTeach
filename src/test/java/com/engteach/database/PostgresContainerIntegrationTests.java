package com.engteach.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Verifies PostgreSQL integration tests can run against a disposable container in isolation.
 *
 * <p>The test also applies the baseline migration to verify a clean database is ready without
 * manual schema changes.
 */
@Tag("integration")
class PostgresContainerIntegrationTests {

    @Test
    void postgresContainerAcceptsConnectionsAndExecutesQueries() throws Exception {
        assumeTrue(isDockerAvailable(), "Docker is not available; skipping PostgreSQL Testcontainers integration test");

        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("engteach")
                .withUsername("engteach")
                .withPassword("engteach")
                .withStartupTimeout(Duration.ofMinutes(5))) {
            postgres.start();

            Flyway.configure()
                    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                    .load()
                    .migrate();

            try (Connection connection = DriverManager.getConnection(
                            postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
                    Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE integration_probe (id SERIAL PRIMARY KEY, name TEXT NOT NULL)");
                statement.execute("INSERT INTO integration_probe (name) VALUES ('ok')");

                try (ResultSet tables = statement.executeQuery(
                        "SELECT table_name FROM information_schema.tables WHERE table_name IN ('learners', 'learner_profiles')")) {
                    assertThat(tables.next()).isTrue();
                    assertThat(tables.next()).isTrue();
                }

                try (ResultSet resultSet = statement.executeQuery("SELECT name FROM integration_probe WHERE id = 1")) {
                    assertThat(resultSet.next()).isTrue();
                    assertThat(resultSet.getString("name")).isEqualTo("ok");
                }
            }

            assertThat(postgres.isRunning()).isTrue();
        }
    }

    private static boolean isDockerAvailable() {
        try {
            DockerClientFactory.instance().client();
            return true;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }
}
