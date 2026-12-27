package de.hunar.insurance;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Migrates a database with products and policies from V20 to V21: known demo products cover exactly
 * their line of business, every other product keeps covering all claim types, and existing policies
 * take over the claim types of their product. Starts its own container (see {@code SharedPostgres}).
 */
@Testcontainers
class ClaimTypeMigrationIntegrationTest {
    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:15-alpine");

    private static final String CLAIM_TYPES_OF_PRODUCTS = """
            select string_agg(p.code || '=' || t.types, ';' order by p.code)
            from products p
            join (select product_id, string_agg(claim_type, ',' order by claim_type) as types
                  from product_claim_types group by product_id) t on t.product_id = p.id
            """;

    private static final String CLAIM_TYPES_OF_POLICIES = """
            select string_agg(c.customer_number || '=' || t.types, ';' order by c.customer_number)
            from policies po
            join customers c on c.id = po.customer_id and c.customer_number like 'M-%'
            join (select policy_id, string_agg(claim_type, ',' order by claim_type) as types
                  from policy_claim_types group by policy_id) t on t.policy_id = po.id
            """;

    @Test
    void assignsClaimTypesToExistingProductsAndPolicies() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("20").load().migrate();

        // V10 already seeds the demo products; only a product unknown to the migration is added here.
        for (String code : new String[] {"CUSTOM-PRODUCT"}) {
            jdbc.update("insert into products (code, name, coverage_limit, premium, active) "
                    + "values (?, ?, 1000.00, 10.00, true)", code, code);
        }
        jdbc.update("insert into customers (customer_number, display_name, email, active) "
                + "values ('M-1', 'Migration One', 'm1@example.test', true), "
                + "('M-2', 'Migration Two', 'm2@example.test', true)");
        jdbc.update("insert into policies (customer_id, product_id, valid_from, valid_to, coverage_limit, "
                + "premium, status, version) select c.id, p.id, current_date, current_date + 365, 1000.00, 10.00, "
                + "'ACTIVE', 0 from customers c, products p where (c.customer_number, p.code) in "
                + "(('M-1', 'DEMO-COMPREHENSIVE'), ('M-2', 'CUSTOM-PRODUCT'))");

        Flyway.configure().dataSource(dataSource).load().migrate();

        String products = jdbc.queryForObject(CLAIM_TYPES_OF_PRODUCTS, String.class);
        assertThat(products).contains("AUTO-KOMFORT=AUTO;")
                .contains("CUSTOM-PRODUCT=AUTO,HOME,LIABILITY,LIFE;")
                .contains("DEMO-COMPREHENSIVE=AUTO,HOME,LIABILITY")
                .contains("HAUSRAT-PLUS=HOME;")
                .contains("PRIVAT-HAFTPFLICHT=LIABILITY;")
                .contains("RISIKO-LEBEN=LIFE");
        assertThat(jdbc.queryForObject(CLAIM_TYPES_OF_POLICIES, String.class))
                .isEqualTo("M-1=AUTO,HOME,LIABILITY;M-2=AUTO,HOME,LIABILITY,LIFE");
        assertThat(jdbc.queryForObject("select count(*) from products p where not exists "
                + "(select 1 from product_claim_types t where t.product_id = p.id)", Integer.class))
                .as("every product covers at least one claim type").isZero();
        assertThat(jdbc.queryForObject("select count(*) from policies p where not exists "
                + "(select 1 from policy_claim_types t where t.policy_id = p.id)", Integer.class))
                .as("every policy covers at least one claim type").isZero();
    }
}
