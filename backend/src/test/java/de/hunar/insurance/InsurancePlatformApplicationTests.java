package de.hunar.insurance;

import static de.hunar.insurance.support.TestIds.id;
import de.hunar.insurance.claim.application.ClaimService;
import de.hunar.insurance.claim.mapper.ClaimMapper;
import de.hunar.insurance.claim.domain.Claim;
import de.hunar.insurance.claim.domain.ClaimRepository;
import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.claim.domain.ClaimStatus;
import de.hunar.insurance.claim.dto.ClaimResponse;
import de.hunar.insurance.claim.dto.CreateClaimRequest;
import de.hunar.insurance.policy.application.PolicyService;
import de.hunar.insurance.policy.domain.Policy;
import de.hunar.insurance.policy.domain.PolicyRepository;
import de.hunar.insurance.shared.domain.DomainException;
import de.hunar.insurance.shared.web.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@SpringBootTest
// Other test classes commit data to the shared database; this class counts on exactly the demo data, so it
// restores it first (the same two files as the reset on the server, see DemoDataResetIntegrationTest).
@Sql(scripts = {"file:../ops/reset-demo-data.sql", "classpath:db/demo-data.sql"},
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS,
        config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
@Transactional
class InsurancePlatformApplicationTests {

    @Autowired
    private ClaimService claimService;

    @Autowired
    private ClaimMapper claimMapper;

    @Autowired
    private PolicyService policyService;

    @Autowired
    private PolicyRepository policyRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private tools.jackson.databind.ObjectMapper objectMapper;

    @Test
    void contextLoads() {
    }

    @Test
    void devProfileInitializesDemoPoliciesAndClaims() {
        assertThat(jdbcTemplate.queryForObject("select count(*) from customers", Integer.class))
                .isEqualTo(50);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from customers where customer_number = 'DEMO-1001'", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from products", Integer.class))
                .isEqualTo(5);
        assertThat(jdbcTemplate.queryForObject("select count(*) from policies", Integer.class))
                .isEqualTo(65);
        assertThat(jdbcTemplate.queryForObject("select count(distinct product_id) from policies", Integer.class))
                .isEqualTo(5);
        assertThat(jdbcTemplate.queryForObject("select count(*) from invoices", Integer.class))
                .isEqualTo(65);
        assertThat(jdbcTemplate.queryForObject("select count(*) from claims", Integer.class))
                .isEqualTo(27);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from claims c join policies p on p.id = c.policy_id " +
                        "where c.occurred_on not between p.valid_from and p.valid_to", Integer.class))
                .isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from payouts", Integer.class))
                .isEqualTo(12);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from products where code = 'DEMO-COMPREHENSIVE'", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from policies p join customers c on c.id = p.customer_id " +
                        "where c.customer_number = 'DEMO-1001'", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from claims cl join policies p on p.id = cl.policy_id " +
                        "join customers c on c.id = p.customer_id where c.customer_number = 'DEMO-1001'",
                Integer.class))
                .isEqualTo(3);
        assertThat(policyService.findPage(PageRequest.of(0, 100)).getContent())
                .hasSize(65)
                .anySatisfy(policy -> {
                    assertThat(policy.customer().displayName()).isEqualTo("Anna Schneider");
                    assertThat(policy.customer().customerNumber()).isEqualTo("DEMO-1001");
                    assertThat(policy.product().name()).isEqualTo("Privat-Komfortschutz");
                });
        assertThat(claimMapper.toPageResponse(claimService.getClaims(PageRequest.of(0, 2,
                        Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))), null))
                        .content())
                .hasSize(2)
                .allSatisfy(claim -> {
                    assertThat(claim.customerNumber()).isEqualTo("DEMO-1001");
                    assertThat(claim.customerName()).isEqualTo("Anna Schneider");
                });
    }

    @Test
    void claimOverviewIsPagedAndCanBeFilteredByPolicy() {
        UUID policyId = jdbcTemplate.queryForObject(
                "select p.id from policies p join customers c on c.id = p.customer_id " +
                        "where c.customer_number = 'DEMO-1001'", UUID.class);
        var pageable = PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "createdAt")
                .and(Sort.by(Sort.Direction.DESC, "id")));

        var allClaims = claimMapper.toPageResponse(claimService.getClaims(pageable, null));
        var policyClaims = claimMapper.toPageResponse(claimService.getClaims(pageable, policyId));

        assertThat(allClaims.content()).hasSize(2);
        assertThat(allClaims.totalElements()).isEqualTo(27);
        assertThat(allClaims.totalPages()).isEqualTo(14);
        assertThat(policyClaims.content()).hasSize(2)
                .allSatisfy(claim -> assertThat(claim.policyId()).isEqualTo(policyId));
        assertThat(policyClaims.totalElements()).isEqualTo(3);
        assertThat(claimMapper.toPageResponse(claimService.getClaims(pageable, id(999_999_999))).totalElements()).isZero();
    }

    @Test
    void createClaim_setsStatusToReceived() {
        ClaimResponse savedClaim = claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(createTestRequest("JUnit-Test: Claim anlegen"))));

        assertThat(savedClaim.id()).isNotNull();
        assertThat(savedClaim.status()).isEqualTo(ClaimStatus.RECEIVED);
        assertThat(savedClaim.createdAt()).isNotNull();
        assertThat(savedClaim.occurredOn()).isEqualTo(LocalDate.now());
    }

    @Test
    void claimTimestampsAreSerializedAsUtcInstants() throws Exception {
        ClaimResponse savedClaim = claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(createTestRequest("JUnit-Test: UTC-Zeitstempel"))));

        String json = objectMapper.writeValueAsString(savedClaim);

        // A trailing "Z" makes clients interpret the value as UTC instead of local time.
        assertThat(json).containsPattern("\"createdAt\":\"\\d{4}-\\d{2}-\\d{2}T[0-9:.]+Z\"");
    }

    @Test
    void updateClaim_allowsReceivedToInReview() {
        // Given: Einen neuen Claim über die echte Service-Methode anlegen
        ClaimResponse savedClaim = claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(createTestRequest("JUnit-Test: Statuswechsel"))));

        // Kontrolle der Ausgangslage
        assertThat(savedClaim.status()).isEqualTo(ClaimStatus.RECEIVED);

        // When: Echte Methode updateClaim(...) aufrufen
        Claim updatedClaim = claimService.updateClaim(
                savedClaim.id(),
                ClaimStatus.IN_REVIEW
        );

        // Then: Der erlaubte Statuswechsel ist erfolgt
        assertThat(updatedClaim.getStatus())
                .isEqualTo(ClaimStatus.IN_REVIEW);
    }

    @Test
    void claimAuditingUsesUtcClockAndVersionIncrementsOnUpdate() {
        ClaimResponse created = claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(createTestRequest("Auditing and version test"))));
        entityManager.flush();

        Claim claim = claimRepository.findById(created.id()).orElseThrow();
        assertThat(claim.getCreatedAt()).isNotNull();
        assertThat(claim.getUpdatedAt()).isNotNull();
        assertThat(claim.getUpdatedAt()).isAfterOrEqualTo(claim.getCreatedAt());
        long initialVersion = claim.getVersion();

        claimService.updateClaim(created.id(), ClaimStatus.IN_REVIEW);
        entityManager.flush();

        assertThat(claim.getVersion()).isGreaterThan(initialVersion);
        assertThat(claim.getUpdatedAt()).isAfterOrEqualTo(claim.getCreatedAt());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentClaimUpdatesAreRejectedByOptimisticLocking() {
        Policy policy = policyRepository.findAll().get(0);
        Claim claim = claimRepository.saveAndFlush(Claim.create(
                policy.getId(),
                LocalDate.now().minusDays(1),
                ClaimType.AUTO,
                "Concurrent update test",
                new BigDecimal("25.00")
        ));

        EntityManager firstEntityManager = entityManagerFactory.createEntityManager();
        EntityManager secondEntityManager = entityManagerFactory.createEntityManager();
        var firstTransaction = firstEntityManager.getTransaction();
        var secondTransaction = secondEntityManager.getTransaction();
        try {
            firstTransaction.begin();
            secondTransaction.begin();
            Claim firstCopy = firstEntityManager.find(Claim.class, claim.getId());
            Claim secondCopy = secondEntityManager.find(Claim.class, claim.getId());

            firstCopy.transitionTo(ClaimStatus.IN_REVIEW);
            firstEntityManager.flush();
            firstTransaction.commit();

            secondCopy.transitionTo(ClaimStatus.IN_REVIEW);
            assertThatThrownBy(secondEntityManager::flush)
                    .isInstanceOf(OptimisticLockException.class);
        } finally {
            if (firstTransaction.isActive()) {
                firstTransaction.rollback();
            }
            if (secondTransaction.isActive()) {
                secondTransaction.rollback();
            }
            firstEntityManager.close();
            secondEntityManager.close();
            // This test runs without a surrounding transaction, so the claim was committed. The
            // database is shared with the other tests: remove it again.
            claimRepository.deleteById(claim.getId());
        }
    }

	@Test
	void updateClaim_rejectsReceivedToApproved() {
		// Given: Einen neuen Claim anlegen
		ClaimResponse savedClaim = claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(
                createTestRequest("JUnit-Test: verbotener Statuswechsel"))));

		// Kontrolle: Neuer Claim startet bei RECEIVED
		assertThat(savedClaim.status())
				.isEqualTo(ClaimStatus.RECEIVED);

		// When + Then:
		// RECEIVED → APPROVED ist verboten und muss eine Exception werfen
		assertThatThrownBy(() ->
				claimService.updateClaim(
						savedClaim.id(),
						ClaimStatus.APPROVED
				)
		).isInstanceOf(DomainException.class)
				.hasMessageContaining("Ungültiger Status-Übergang");
	}

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void customerCannotReportClaimForAnotherCustomersPolicy() {
        // The demo login "customer" represents DEMO-1001; the test policy belongs to someone else.
        CreateClaimRequest foreignPolicy = createTestRequest("Fremde Police");

        assertThatThrownBy(() -> claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(foreignPolicy))))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void customerCanReportClaimForOwnPolicy() {
        UUID ownPolicyId = createPolicyFor("DEMO-1001");
        CreateClaimRequest request = new CreateClaimRequest(ownPolicyId, LocalDate.now(), "DEMO-1001",
                ClaimType.AUTO, "Eigene Police", new BigDecimal("100.00"));

        assertThat(claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(request))).status()).isEqualTo(ClaimStatus.RECEIVED);
    }

    @Test
    @WithMockUser(username = "clerk", roles = "CLERK")
    void clerkCanReportClaimForAnyCustomer() {
        assertThat(claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(createTestRequest("Erfasst durch Sachbearbeiter")))).status())
                .isEqualTo(ClaimStatus.RECEIVED);
    }

    @Test
    void openClaimCanStillBeApprovedAfterThePolicyIsCancelled() {
        // Loss-occurrence principle: the loss happened while the policy was in force.
        ClaimResponse claim = claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(createTestRequest("Schaden vor dem Storno"))));
        claimService.updateClaim(claim.id(), ClaimStatus.IN_REVIEW);

        policyService.cancel(claim.policyId(), null);

        assertThat(claimService.updateClaim(claim.id(), ClaimStatus.APPROVED).getStatus())
                .isEqualTo(ClaimStatus.APPROVED);
    }

    @Test
    void lossBeforeTheCancellationCanStillBeReportedAfterwards() {
        CreateClaimRequest request = createTestRequest("Nachmeldung nach Storno");
        policyService.cancel(request.policyId(), null);

        assertThat(claimMapper.toResponse(claimService.createClaim(claimMapper.toCommand(request))).status()).isEqualTo(ClaimStatus.RECEIVED);
    }

	@Test
	void getClaimById_throwsExceptionForNonExistingId() {
		// Given: Eine ID, die sicher nicht existiert
		UUID nonExistingId = id(999_998);

		// When + Then:
		// getClaimById(...) muss eine ResourceNotFoundException werfen
		assertThatThrownBy(() ->
				claimService.getClaimById(nonExistingId)
		).isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("Claim not found: " + nonExistingId);
	}

    private CreateClaimRequest createTestRequest(String description) {
        TestPolicy policy = createTestPolicy();
        return new CreateClaimRequest(policy.id(), LocalDate.now(), policy.customerNumber(),
                ClaimType.AUTO, description, new BigDecimal("100.00"));
    }

    private TestPolicy createTestPolicy() {
        String suffix = UUID.randomUUID().toString();
        jdbcTemplate.update(
                "insert into customers (customer_number, display_name, email, active) values (?, ?, ?, true)",
                "TEST-" + suffix, "Test Customer", suffix + "@example.test");
        UUID customerId = jdbcTemplate.queryForObject(
                "select id from customers where customer_number = ?", UUID.class, "TEST-" + suffix);
        jdbcTemplate.update(
                "insert into products (code, name, coverage_limit, premium, active) values (?, ?, ?, ?, true)",
                "TEST-" + suffix, "Test Product", new BigDecimal("100000.00"), new BigDecimal("10.00"));
        UUID productId = jdbcTemplate.queryForObject(
                "select id from products where code = ?", UUID.class, "TEST-" + suffix);
        Policy policy = policyRepository.save(new Policy(customerId, productId, LocalDate.now().minusDays(1),
                LocalDate.now().plusYears(1), new BigDecimal("100000.00"), new BigDecimal("10.00")));
        return new TestPolicy(policy.getId(), "TEST-" + suffix);
    }

    private UUID createPolicyFor(String customerNumber) {
        String suffix = UUID.randomUUID().toString();
        UUID customerId = jdbcTemplate.queryForObject(
                "select id from customers where customer_number = ?", UUID.class, customerNumber);
        jdbcTemplate.update(
                "insert into products (code, name, coverage_limit, premium, active) values (?, ?, ?, ?, true)",
                "TEST-" + suffix, "Test Product", new BigDecimal("100000.00"), new BigDecimal("10.00"));
        UUID productId = jdbcTemplate.queryForObject(
                "select id from products where code = ?", UUID.class, "TEST-" + suffix);
        return policyRepository.save(new Policy(customerId, productId, LocalDate.now().minusDays(1),
                LocalDate.now().plusYears(1), new BigDecimal("100000.00"), new BigDecimal("10.00"))).getId();
    }

    private record TestPolicy(UUID id, String customerNumber) {}
}