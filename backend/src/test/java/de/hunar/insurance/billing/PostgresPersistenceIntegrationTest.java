package de.hunar.insurance.billing;

import static de.hunar.insurance.support.TestIds.id;
import de.hunar.insurance.billing.domain.Invoice;
import de.hunar.insurance.billing.domain.InvoiceRepository;
import de.hunar.insurance.shared.domain.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs all Flyway migrations against a real PostgreSQL and starts the application with
 * {@code ddl-auto: validate}, so every JPA mapping (including the event outbox tables) must
 * match the migrated schema. Skipped only locally without Docker, never in CI.
 */
@DisabledIf("de.hunar.insurance.support.DockerAvailability#skipLocallyWithoutDocker")
@Testcontainers
@SpringBootTest
@ActiveProfiles("prod")
class PostgresPersistenceIntegrationTest {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine");

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @BeforeEach
    void clearInvoices() {
        jdbcTemplate.update("delete from invoices");
    }

    @Test
    void appliesAllFlywayMigrationsToPostgresAndEnforcesOneInvoicePerPolicy() {
        Integer appliedMigrations = jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where success = true",
                Integer.class);
        assertThat(appliedMigrations).isEqualTo(19);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name in "
                        + "('event_publication', 'event_publication_archive')",
                Integer.class)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForList(
                "select data_type from information_schema.columns where table_name = 'claims' "
                        + "and column_name in ('created_at', 'updated_at')",
                String.class)).containsOnly("timestamp with time zone");

        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> invoiceRepository.saveAndFlush(
                Invoice.create(id(9001), id(7001), Money.eur(new BigDecimal("125.00")))));

        assertThatThrownBy(() -> transaction.executeWithoutResult(status ->
                invoiceRepository.saveAndFlush(
                        Invoice.create(id(9001), id(7001), Money.eur(new BigDecimal("125.00"))))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
