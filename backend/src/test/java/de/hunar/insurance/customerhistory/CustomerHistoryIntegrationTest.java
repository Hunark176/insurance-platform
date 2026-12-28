package de.hunar.insurance.customerhistory;

import de.hunar.insurance.claim.application.ClaimService;
import de.hunar.insurance.claim.application.CreateClaimCommand;
import de.hunar.insurance.claim.domain.ClaimStatus;
import de.hunar.insurance.customerhistory.application.CustomerHistoryService;
import de.hunar.insurance.policy.application.IssuePolicyCommand;
import de.hunar.insurance.policy.application.PolicyService;
import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.shared.web.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/** The history of a customer covers their policies, claims and billing documents, and nothing else. */
@SpringBootTest
@TestPropertySource(properties = "insurance.events.maintenance.enabled=false")
@WithMockUser(username = "admin", roles = "ADMIN")
class CustomerHistoryIntegrationTest {
    @Autowired
    private CustomerHistoryService history;
    @Autowired
    private PolicyService policyService;
    @Autowired
    private ClaimService claimService;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void collectsTheEntriesOfAllRecordsOfTheCustomer() {
        String number = "HIS-" + UUID.randomUUID().toString().substring(0, 8);
        UUID customerId = customer(number);
        UUID otherCustomerId = customer(number + "-B");
        UUID productId = product(number);
        LocalDate today = LocalDate.now();

        UUID policyId = policyService.issue(new IssuePolicyCommand(
                customerId, productId, today.minusDays(10), today.plusDays(100))).policy().getId();
        UUID otherPolicyId = policyService.issue(new IssuePolicyCommand(
                otherCustomerId, productId, today.minusDays(10), today.plusDays(100))).policy().getId();
        UUID claimId = claimService.createClaim(new CreateClaimCommand(
                policyId, today, number, ClaimType.AUTO, "Glasschaden", new BigDecimal("100.00"))).claim().getId();
        claimService.updateClaim(claimId, ClaimStatus.IN_REVIEW);

        // The invoice is created by an event listener after the commit.
        await().untilAsserted(() -> assertThat(history.findHistory(customerId, PageRequest.of(0, 50)))
                .extracting(entry -> entry.entityType() + " " + entry.action())
                .containsExactlyInAnyOrder(
                        "POLICY CREATED", "INVOICE CREATED", "CLAIM CREATED", "CLAIM STATUS_CHANGED"));
        assertThat(history.findHistory(customerId, PageRequest.of(0, 50)))
                .noneMatch(entry -> entry.entityId().equals(otherPolicyId.toString()));
    }

    @Test
    void rejectsAnUnknownCustomer() {
        assertThatThrownBy(() -> history.findHistory(UUID.randomUUID(), PageRequest.of(0, 50)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private UUID customer(String number) {
        jdbc.update("insert into customers (customer_number, display_name, email, active) values (?, ?, ?, true)",
                number, "History Test", number + "@example.test");
        return jdbc.queryForObject("select id from customers where customer_number = ?", UUID.class, number);
    }

    private UUID product(String code) {
        jdbc.update("insert into products (code, name, coverage_limit, premium, active) values (?, ?, ?, ?, true)",
                code, "History Product", new BigDecimal("10000.00"), new BigDecimal("100.00"));
        UUID id = jdbc.queryForObject("select id from products where code = ?", UUID.class, code);
        jdbc.update("insert into product_claim_types (product_id, claim_type) values (?, 'AUTO')", id);
        return id;
    }
}
