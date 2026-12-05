package de.hunar.insurance;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Migrates a database that already contains data from numeric ids (V18) to UUIDs (V19), the
 * situation of the live system. Skipped only locally without Docker, never in CI.
 */
@DisabledIf("de.hunar.insurance.support.DockerAvailability#skipLocallyWithoutDocker")
@Testcontainers
class UuidMigrationIntegrationTest {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine");

    private static final String RELATIONS = """
            select string_agg(c.customer_number || '/' || pr.code || '/' || p.valid_from || '/'
                       || coalesce(cl.description, '-') || '/' || coalesce(pay.amount::text, '-'), ';'
                   order by c.customer_number, pr.code, p.valid_from, cl.description)
            from policies p
            join customers c on c.id = p.customer_id
            join products pr on pr.id = p.product_id
            left join claims cl on cl.policy_id = p.id
            left join payouts pay on pay.claim_id = cl.id
            """;

    @Test
    void keepsAllRowsRelationshipsAndStoredReferences() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("18").load().migrate();

        jdbc.update("insert into audit_entries (occurred_at, actor, action, entity_type, entity_id, summary) "
                + "values (now(), 'clerk', 'CREATED', 'PAYOUT', '26', 'claimId=7,policyId=11')");
        String event = "{\"claimId\":7,\"policyId\":11,\"amount\":{\"amount\":125.00,\"currency\":\"EUR\"}}";
        jdbc.update("insert into event_publication (id, listener_id, event_type, serialized_event, publication_date) "
                + "values (gen_random_uuid(), 'listener', 'type', ?, now())", event);
        String relationsBefore = jdbc.queryForObject(RELATIONS, String.class);
        long claimsBefore = count(jdbc, "claims");
        List<String> customersInIdOrder = customerNumbersById(jdbc);

        Flyway.configure().dataSource(dataSource).load().migrate();

        assertThat(jdbc.queryForObject(RELATIONS, String.class)).isEqualTo(relationsBefore).isNotBlank();
        assertThat(count(jdbc, "claims")).isEqualTo(claimsBefore).isPositive();
        assertThat(customerNumbersById(jdbc)).isEqualTo(customersInIdOrder);
        assertThat(jdbc.queryForList("select distinct data_type from information_schema.columns "
                + "where table_schema = 'public' and (column_name = 'id' or column_name in "
                + "('customer_id', 'product_id', 'policy_id', 'claim_id'))", String.class))
                .containsExactly("uuid");
        assertThat(jdbc.queryForObject("select count(*) from pg_constraint where contype = 'f' "
                + "and confrelid in ('customers'::regclass, 'products'::regclass, 'policies'::regclass)",
                Integer.class)).isEqualTo(3);

        assertThat(jdbc.queryForObject("select entity_id || ' ' || summary from audit_entries "
                + "where entity_type = 'PAYOUT'", String.class))
                .isEqualTo(legacy(26) + " claimId=" + legacy(7) + ",policyId=" + legacy(11));
        assertThat(jdbc.queryForObject("select serialized_event from event_publication", String.class))
                .isEqualTo(event.replace(":7,", ":\"" + legacy(7) + "\",")
                        .replace(":11,", ":\"" + legacy(11) + "\","));

        // Plain inserts (demo data) get a new UUIDv7 that sorts after all migrated rows.
        UUID created = jdbc.queryForObject("insert into customers (customer_number, display_name, email, active) "
                + "values ('NEW-1', 'Neu', 'neu@example.test', true) returning id", UUID.class);
        assertThat(created.version()).isEqualTo(7);
        assertThat(customerNumbersById(jdbc)).last().isEqualTo("NEW-1");
    }

    private static String legacy(long number) {
        return "00000000-0000-7000-8000-%012x".formatted(number);
    }

    private static long count(JdbcTemplate jdbc, String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    private static List<String> customerNumbersById(JdbcTemplate jdbc) {
        return jdbc.queryForList("select customer_number from customers order by id", String.class);
    }
}
