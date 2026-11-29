package com.thuytuan.giadung.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SqlServerConnectionConfigTest {
    private final SqlServerConnectionConfig config = new SqlServerConnectionConfig();
    private final SpringApplication application = new SpringApplication(SqlServerConnectionConfigTest.class);
    private final MockEnvironment environment = new MockEnvironment()
        .withProperty("spring.datasource.url", "jdbc:sqlserver://localhost:1433")
        .withProperty("spring.datasource.username", "${DATABASE_USERNAME:ankhoi_app}")
        .withProperty("spring.datasource.password", "${DATABASE_PASSWORD:}");

    @Test
    void reportsMissingPasswordBeforeConnecting() {
        var error = assertThrows(IllegalStateException.class,
            () -> config.postProcessEnvironment(environment, application));
        assertTrue(error.getMessage().contains("DATABASE_PASSWORD"));
    }

    @Test
    void resolvesCredentialsFromEnvironment() {
        environment.withProperty("DATABASE_USERNAME", "testuser")
            .withProperty("DATABASE_PASSWORD", "fake-test-value");
        assertDoesNotThrow(() -> config.postProcessEnvironment(environment, application));
    }

    @Test
    void acceptsExistingSpringDatasourceEnvironmentOverrides() {
        environment.getPropertySources().addFirst(new SystemEnvironmentPropertySource(
            "test-env", Map.of("SPRING_DATASOURCE_PASSWORD", "fake-test-value")));
        assertDoesNotThrow(() -> config.postProcessEnvironment(environment, application));
    }

    @Test
    void leavesOtherDatabasesAlone() {
        environment.setProperty("spring.datasource.url", "jdbc:h2:mem:test");
        assertDoesNotThrow(() -> config.postProcessEnvironment(environment, application));
    }
}
