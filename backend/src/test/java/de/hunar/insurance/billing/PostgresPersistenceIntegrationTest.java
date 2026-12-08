package de.hunar.insurance.billing;

import static de.hunar.insurance.support.TestIds.id;
import de.hunar.insurance.billing.domain.Invoice;
import de.hunar.insurance.billing.domain.InvoiceRepository;
import de.hunar.insurance.shared.domain.Money;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.metamodel.EntityType;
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
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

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

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    /** The column part of {@code CREATE INDEX ... USING btree (a, b DESC)}. */
    private static final Pattern INDEX_COLUMNS = Pattern.compile("USING \\w+ \\((.*)\\)$");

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

    /**
     * {@code ddl-auto: validate} checks tables and columns but ignores indexes, so the
     * {@code @Index} declarations (used by Hibernate to build the H2 schema) and the Flyway
     * migrations (the real schema) could drift apart unnoticed. This compares both directions
     * for every table that belongs to one of our entities; indexes that back a primary key or
     * unique constraint are left out, those are covered by the column mappings.
     */
    @Test
    void declaresExactlyTheIndexesThatFlywayCreates() {
        Map<String, String> declared = new TreeMap<>();
        Set<String> entityTables = new TreeSet<>();
        for (EntityType<?> entity : entityManagerFactory.getMetamodel().getEntities()) {
            Table table = entity.getJavaType().getAnnotation(Table.class);
            if (table == null || !entity.getJavaType().getPackageName().startsWith("de.hunar.insurance")) {
                continue;
            }
            entityTables.add(table.name());
            for (Index index : table.indexes()) {
                declared.put(index.name(), table.name() + " (" + normalizeColumns(index.columnList()) + ")");
            }
        }

        Map<String, String> migrated = new TreeMap<>();
        jdbcTemplate.query("""
                select t.relname as table_name, i.relname as index_name,
                       pg_get_indexdef(ix.indexrelid) as definition
                from pg_index ix
                join pg_class i on i.oid = ix.indexrelid
                join pg_class t on t.oid = ix.indrelid
                join pg_namespace n on n.oid = t.relnamespace
                where n.nspname = current_schema()
                  and not exists (select 1 from pg_constraint c where c.conindid = ix.indexrelid)
                """, row -> {
            String tableName = row.getString("table_name");
            if (entityTables.contains(tableName)) {
                Matcher columns = INDEX_COLUMNS.matcher(row.getString("definition"));
                assertThat(columns.find()).as(row.getString("definition")).isTrue();
                migrated.put(row.getString("index_name"),
                        tableName + " (" + normalizeColumns(columns.group(1)) + ")");
            }
        });

        assertThat(declared).as("@Index declarations compared with the Flyway schema").isEqualTo(migrated);
    }

    /** Lower-cases and trims the column list; ascending order is PostgreSQL's default and not printed. */
    private static String normalizeColumns(String columnList) {
        return Arrays.stream(columnList.split(","))
                .map(column -> column.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT))
                .map(column -> column.endsWith(" asc") ? column.substring(0, column.length() - 4) : column)
                .collect(Collectors.joining(", "));
    }
}
