package de.hunar.insurance.policy;

import java.util.UUID;
import de.hunar.insurance.policy.application.PolicyService;
import de.hunar.insurance.policy.application.PolicyDetails;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards against N+1 lookups across module boundaries: listing policies must use a constant
 * number of SQL statements, independent of how many policies, customers and products exist.
 */
@SpringBootTest
@TestPropertySource(properties = {
        "insurance.events.maintenance.enabled=false",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
class PolicyQueryCountTest {

    /**
     * Page and count query for the policies, one batch query each for customers and products, and
     * one query each for the claim types of the policies and of the products.
     */
    private static final long MAX_STATEMENTS = 6;

    @Autowired
    private PolicyService policyService;
    @Autowired
    private PolicyApi policyApi;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Statistics statistics;

    @BeforeEach
    void resetStatistics() {
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    @Test
    void listingPoliciesUsesAConstantNumberOfQueries() {
        List<PolicyDetails> policies = policyService.findPage(PageRequest.of(0, 100)).getContent();

        // The demo data must contain several customers and products, otherwise the test proves nothing.
        assertThat(policies.stream().map(policy -> policy.customer().id()).distinct().count()).isGreaterThan(1);
        assertThat(policies.stream().map(policy -> policy.product().id()).distinct().count()).isGreaterThan(1);
        assertThat(policies).allSatisfy(policy -> {
            assertThat(policy.customer().displayName()).isNotBlank();
            assertThat(policy.product().name()).isNotBlank();
        });
        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(MAX_STATEMENTS);
    }

    @Test
    void loadingSnapshotsForSeveralPoliciesUsesAConstantNumberOfQueries() {
        List<UUID> ids = policyService.findPage(PageRequest.of(0, 100)).getContent().stream()
                .map(details -> details.policy().getId()).toList();
        statistics.clear();

        List<PolicySnapshot> snapshots = policyApi.getSnapshots(ids);

        assertThat(snapshots).hasSameSizeAs(ids);
        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(4);
    }
}
