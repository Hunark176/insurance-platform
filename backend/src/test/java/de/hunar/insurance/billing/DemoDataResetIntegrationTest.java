package de.hunar.insurance.billing;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs exactly the SQL of {@code ops/reset-demo-data.sh} against PostgreSQL: the reset restores
 * the original demo data, and a failure during the reset leaves the existing data untouched.
 * Needs Docker, like all tests (see {@code SharedPostgres}).
 */
@Testcontainers
@SpringBootTest
@ActiveProfiles("prod")
class DemoDataResetIntegrationTest {
    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:15-alpine");

    private static final FileSystemResource RESET_SQL = new FileSystemResource("../ops/reset-demo-data.sql");
    private static final FileSystemResource DEMO_DATA = new FileSystemResource("src/main/resources/db/demo-data.sql");

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void resetRestoresTheDemoDataAndRemovesVisitorChanges() {
        jdbcTemplate.update("insert into customers (customer_number, display_name, email, active) "
                + "values ('VISITOR-1', 'Besucher', 'visitor@example.test', true)");

        runInOneTransaction(new ResourceDatabasePopulator(RESET_SQL, DEMO_DATA));

        assertThat(count("customers")).isEqualTo(50);
        assertThat(count("policies")).isEqualTo(65);
        // Every demo record has a history, otherwise the audit trail of the demo is empty.
        for (String table : new String[]{"customers", "products", "policies", "claims", "invoices",
                "payouts", "credit_notes"}) {
            assertThat(jdbcTemplate.queryForObject("select count(*) from " + table + " t where not exists "
                    + "(select 1 from audit_entries a where a.entity_id = t.id::text and a.action = 'CREATED')",
                    Integer.class)).as(table).isZero();
        }
        assertThat(count("claims")).isPositive();
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from customers where customer_number = 'VISITOR-1'", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from policies p join products pr on pr.id = p.product_id "
                        + "where pr.code = 'PRIVAT-HAFTPFLICHT' and p.annual_aggregate_limit is null", Integer.class))
                .as("annual aggregate of liability policies is restored")
                .isZero();
        assertThat(jdbcTemplate.queryForObject("""
                select string_agg(pr.code || '=' || t.types, ';' order by pr.code)
                from products pr
                join (select product_id, string_agg(claim_type, ',' order by claim_type) as types
                      from product_claim_types group by product_id) t on t.product_id = pr.id
                """, String.class))
                .as("claim types of the demo products are restored")
                .isEqualTo("AUTO-KOMFORT=AUTO;DEMO-COMPREHENSIVE=AUTO,HOME,LIABILITY;HAUSRAT-PLUS=HOME;"
                        + "PRIVAT-HAFTPFLICHT=LIABILITY;RISIKO-LEBEN=LIFE");
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from policies p where not exists "
                        + "(select 1 from policy_claim_types t where t.policy_id = p.id)", Integer.class))
                .as("every policy has claim types").isZero();
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from claims c where not exists (select 1 from policy_claim_types t "
                        + "where t.policy_id = c.policy_id and t.claim_type = c.claim_type)", Integer.class))
                .as("every demo claim has a claim type covered by its policy").isZero();
        assertThat(count("credit_notes"))
                .as("cancelled demo policies come with credit notes").isGreaterThanOrEqualTo(3);
        assertThat(jdbcTemplate.queryForObject(
                "select count(distinct customer_id) = count(*) from credit_notes", Boolean.class))
                .as("credit notes belong to different customers").isTrue();
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from credit_notes n join policies p on p.id = n.policy_id "
                        + "where p.status <> 'CANCELLED' or n.customer_id <> p.customer_id "
                        + "or n.term_days <> p.valid_to - p.valid_from + 1 "
                        + "or n.credited_days <> p.valid_to - p.cancelled_on "
                        + "or n.amount <> round(p.premium * n.credited_days / n.term_days, 2)", Integer.class))
                .as("every credit note matches its cancelled policy and the pro-rata formula").isZero();
    }

    @Test
    void failedResetLeavesTheExistingDataUntouched() {
        int customersBefore = count("customers");
        ByteArrayResource brokenDemoData = new ByteArrayResource(
                "insert into customers (no_such_column) values (1);".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> runInOneTransaction(new ResourceDatabasePopulator(RESET_SQL, brokenDemoData)))
                .isInstanceOf(RuntimeException.class);

        // The TRUNCATE was rolled back together with the failed insert: the site is never empty.
        assertThat(count("customers")).isEqualTo(customersBefore).isPositive();
    }

    /** Same guarantee as {@code psql --single-transaction}: all statements commit or none. */
    private void runInOneTransaction(ResourceDatabasePopulator populator) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> populator.execute(dataSource));
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
    }
}
