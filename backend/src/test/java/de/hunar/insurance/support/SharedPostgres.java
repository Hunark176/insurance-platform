package de.hunar.insurance.support;

import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Profiles;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * One PostgreSQL container for the whole test suite.
 *
 * <p>Every Spring test (full {@code @SpringBootTest}, {@code @DataJpaTest}, {@code @WebMvcTest})
 * runs against the same PostgreSQL 15 that production uses, with the schema created by the Flyway
 * migrations and {@code ddl-auto: validate}. There is no second database dialect to keep in sync.</p>
 *
 * <p>The initializer is registered in {@code META-INF/spring.factories} (test resources), so no
 * test needs an annotation. The container starts once per JVM, on the first Spring context, and is
 * removed by Testcontainers when the JVM exits. All contexts share its database, as they shared
 * the in-memory database before.</p>
 *
 * <p>Tests with the {@code prod} profile start their own container, because they change the whole
 * database (reset of the demo data, migration from an old schema) and bring their own datasource
 * properties; this initializer leaves them alone.</p>
 */
public final class SharedPostgres implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    /** Same major version as production ({@code docker-compose.prod.yml}). */
    public static final String IMAGE = "postgres:15-alpine";

    private static PostgreSQLContainer container;

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        if (context.getEnvironment().acceptsProfiles(Profiles.of("prod"))) {
            return;
        }
        PostgreSQLContainer postgres = container();
        TestPropertyValues.of(
                "spring.datasource.url=" + postgres.getJdbcUrl(),
                "spring.datasource.username=" + postgres.getUsername(),
                "spring.datasource.password=" + postgres.getPassword()
        ).applyTo(context);
    }

    private static synchronized PostgreSQLContainer container() {
        if (container == null) {
            if (!DockerClientFactory.instance().isDockerAvailable()) {
                throw new IllegalStateException(
                        "The tests need Docker for PostgreSQL (Testcontainers), but no Docker daemon is "
                                + "reachable. Start Docker Desktop (or the Docker service) and run the tests again.");
            }
            PostgreSQLContainer postgres = new PostgreSQLContainer(IMAGE);
            postgres.start();
            container = postgres;
        }
        return container;
    }
}
