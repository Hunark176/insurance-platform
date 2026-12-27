package de.hunar.insurance.claim;

import static de.hunar.insurance.support.TestIds.id;
import de.hunar.insurance.claim.application.ClaimDetails;
import de.hunar.insurance.claim.application.ClaimService;
import de.hunar.insurance.claim.application.CreateClaimCommand;
import de.hunar.insurance.audit.AuditTrailApi;
import de.hunar.insurance.claim.domain.Claim;
import de.hunar.insurance.claim.domain.ClaimRepository;
import de.hunar.insurance.claim.domain.ClaimStatus;
import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.claim.events.ClaimApprovedEvent;
import de.hunar.insurance.policy.PolicyApi;
import de.hunar.insurance.policy.PolicySnapshot;
import de.hunar.insurance.policy.PolicyYear;
import de.hunar.insurance.shared.domain.DomainException;
import de.hunar.insurance.shared.domain.Money;
import de.hunar.insurance.shared.security.CustomerAccessPolicy;
import de.hunar.insurance.shared.web.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    @Mock
    private ClaimRepository claimRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private PolicyApi policyApi;
    @Mock
    private AuditTrailApi auditTrail;
    @Mock
    private CustomerAccessPolicy customerAccess;

    private ClaimService claimService;
    private final Clock clock = Clock.fixed(Instant.parse("2026-09-29T12:00:00Z"), ZoneOffset.UTC);
    private final LocalDate lossDate = LocalDate.of(2026, 9, 20);
    private final PolicySnapshot policy = new PolicySnapshot(id(10), id(20), "C-20", "Test Customer", id(30),
            lossDate.minusMonths(1), lossDate.plusMonths(1),
            Money.eur(new BigDecimal("100000.00")), null, EnumSet.allOf(ClaimType.class));

    @BeforeEach
    void setUp() {
        claimService = new ClaimService(claimRepository, eventPublisher, policyApi, clock, auditTrail,
                customerAccess);
        // Default: the caller may act for the customer; denial is covered by a dedicated test.
        lenient().when(customerAccess.canActFor(any())).thenReturn(true);
    }

    @Test
    void createClaimRejectsCustomerActingForAnotherCustomer() {
        CreateClaimCommand command = validCommand();
        when(policyApi.getSnapshot(policy.id())).thenReturn(policy);
        when(customerAccess.canActFor(policy.customerNumber())).thenReturn(false);

        assertThatThrownBy(() -> claimService.createClaim(command))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("own policies");
        verify(policyApi, never()).isCoveredOn(any(), any());
        verifyNoInteractions(claimRepository);
    }

    @Test
    void createClaimSetsReceivedAndRequiresMatchingActivePolicy() {
        CreateClaimCommand command = validCommand();
        when(policyApi.getSnapshot(policy.id())).thenReturn(policy);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(true);
        when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> {
            Claim claim = invocation.getArgument(0);
            ReflectionTestUtils.setField(claim, "id", id(1));
            return claim;
        });

        ClaimDetails result = claimService.createClaim(command);

        ArgumentCaptor<Claim> savedClaim = ArgumentCaptor.forClass(Claim.class);
        verify(claimRepository).save(savedClaim.capture());
        assertThat(savedClaim.getValue().getPolicyId()).isEqualTo(policy.id());
        assertThat(savedClaim.getValue().getOccurredOn()).isEqualTo(lossDate);
        assertThat(savedClaim.getValue().getStatus()).isEqualTo(ClaimStatus.RECEIVED);
        assertThat(result.claim()).isSameAs(savedClaim.getValue());
        assertThat(result.policy()).isEqualTo(policy);
    }

    @Test
    void getClaimsFiltersAndCombinesOnlyTheRequestedPageWithPolicies() {
        Pageable pageable = PageRequest.of(1, 2, Sort.by("createdAt").descending());
        Claim claim = reviewClaim(new BigDecimal("250.00"));
        when(claimRepository.findByPolicyId(policy.id(), pageable))
                .thenReturn(new PageImpl<>(List.of(claim), pageable, 5));
        when(policyApi.getSnapshots(List.of(policy.id()))).thenReturn(List.of(policy));

        Page<ClaimDetails> result = claimService.getClaims(pageable, policy.id());

        assertThat(result.getContent()).containsExactly(new ClaimDetails(claim, policy));
        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(2);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.isFirst()).isFalse();
        assertThat(result.isLast()).isFalse();
        verify(claimRepository).findByPolicyId(policy.id(), pageable);
        verify(claimRepository, never()).findAll(any(Pageable.class));
        verify(policyApi).getSnapshots(List.of(policy.id()));
    }

    @Test
    void createClaimRejectsCustomerThatDoesNotOwnPolicy() {
        CreateClaimCommand command = new CreateClaimCommand(policy.id(), lossDate, "OTHER-CUSTOMER",
                ClaimType.AUTO, "Loss", new BigDecimal("100.00"));
        when(policyApi.getSnapshot(policy.id())).thenReturn(policy);

        assertThatThrownBy(() -> claimService.createClaim(command))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Customer does not match");
        verify(policyApi, never()).isCoveredOn(any(), any());
        verifyNoInteractions(claimRepository);
    }

    @Test
    void createClaimRejectsLossOutsidePolicyCoveragePeriod() {
        CreateClaimCommand command = validCommand();
        when(policyApi.getSnapshot(policy.id())).thenReturn(policy);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(false);

        assertThatThrownBy(() -> claimService.createClaim(command))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("did not provide coverage");
        verifyNoInteractions(claimRepository);
    }

    @Test
    void createClaimRejectsFutureLossDateUsingInjectedClock() {
        CreateClaimCommand command = new CreateClaimCommand(policy.id(), lossDate.plusDays(10),
                policy.customerNumber(), ClaimType.AUTO, "Future loss", new BigDecimal("100.00"));

        assertThatThrownBy(() -> claimService.createClaim(command))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("today or in the past");
        verifyNoInteractions(policyApi, claimRepository);
    }

    @Test
    void statusTransitionRequiresClaimToExist() {
        when(claimRepository.findById(id(404))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> claimService.updateClaim(id(404), ClaimStatus.IN_REVIEW))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Claim not found");
    }

    @Test
    void approvalRequiresCoveredLossAndAmountWithinLimit() {
        Claim claim = reviewClaim(new BigDecimal("500.00"));
        when(claimRepository.findById(id(7))).thenReturn(Optional.of(claim));
        when(policyApi.lockForClaimApproval(policy.id())).thenReturn(policy);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(true);
        when(claimRepository.save(claim)).thenReturn(claim);

        Claim result = claimService.updateClaim(id(7), ClaimStatus.APPROVED);

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        ArgumentCaptor<ClaimApprovedEvent> event = ArgumentCaptor.forClass(ClaimApprovedEvent.class);
        verify(eventPublisher).publishEvent((Object) event.capture());
        assertThat(event.getValue().claimId()).isEqualTo(id(7));
        assertThat(event.getValue().policyId()).isEqualTo(policy.id());
    }

    @Test
    void approvalRejectsAmountAboveCoverageLimit() {
        Claim claim = reviewClaim(new BigDecimal("100000.01"));
        when(claimRepository.findById(id(7))).thenReturn(Optional.of(claim));
        when(policyApi.lockForClaimApproval(policy.id())).thenReturn(policy);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(true);

        assertThatThrownBy(() -> claimService.updateClaim(id(7), ClaimStatus.APPROVED))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("exceeds the policy coverage limit");
        verify(claimRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createClaimRejectsClaimTypeThePolicyDoesNotCover() {
        PolicySnapshot liability = withClaimTypes(ClaimType.LIABILITY);
        when(policyApi.getSnapshot(policy.id())).thenReturn(liability);

        assertThatThrownBy(() -> claimService.createClaim(validCommand()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("does not cover claims of type AUTO");
        verifyNoInteractions(claimRepository);
    }

    @Test
    void createClaimAcceptsEveryClaimTypeOfAPolicyWithSeveralClaimTypes() {
        PolicySnapshot comprehensive = withClaimTypes(ClaimType.AUTO, ClaimType.HOME, ClaimType.LIABILITY);
        when(policyApi.getSnapshot(policy.id())).thenReturn(comprehensive);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(true);
        when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> {
            Claim saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", id(1));
            return saved;
        });

        for (ClaimType type : List.of(ClaimType.AUTO, ClaimType.HOME, ClaimType.LIABILITY)) {
            CreateClaimCommand command = new CreateClaimCommand(policy.id(), lossDate, policy.customerNumber(),
                    type, "Loss", new BigDecimal("100.00"));
            assertThat(claimService.createClaim(command).claim().getClaimType()).isEqualTo(type);
        }
        assertThatThrownBy(() -> claimService.createClaim(new CreateClaimCommand(policy.id(), lossDate,
                policy.customerNumber(), ClaimType.LIFE, "Loss", new BigDecimal("100.00"))))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("does not cover claims of type LIFE");
    }

    @Test
    void approvalRejectsClaimTypeThePolicyDoesNotCover() {
        Claim claim = reviewClaim(new BigDecimal("500.00"));
        when(claimRepository.findById(id(7))).thenReturn(Optional.of(claim));
        when(policyApi.lockForClaimApproval(policy.id())).thenReturn(withClaimTypes(ClaimType.HOME));

        assertThatThrownBy(() -> claimService.updateClaim(id(7), ClaimStatus.APPROVED))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("does not cover claims of type AUTO");
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.IN_REVIEW);
        verify(claimRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void anUncoveredClaimTypeCanStillBeRejected() {
        Claim claim = reviewClaim(new BigDecimal("500.00"));
        when(claimRepository.findById(id(7))).thenReturn(Optional.of(claim));
        when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> invocation.getArgument(0));

        claimService.updateClaim(id(7), ClaimStatus.REJECTED);

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.REJECTED);
    }

    @Test
    void approvalRejectsPolicyWithoutCoverageAtLossDate() {
        Claim claim = reviewClaim(new BigDecimal("500.00"));
        when(claimRepository.findById(id(7))).thenReturn(Optional.of(claim));
        when(policyApi.lockForClaimApproval(policy.id())).thenReturn(policy);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(false);

        assertThatThrownBy(() -> claimService.updateClaim(id(7), ClaimStatus.APPROVED))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("did not provide coverage");
        verify(claimRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void approvalRejectsAmountAboveTheRemainingAnnualAggregate() {
        PolicySnapshot liability = withAnnualAggregate("150000.00");
        PolicyYear year = liability.policyYearOf(lossDate);
        Claim claim = reviewClaim(new BigDecimal("60000.00"));
        when(claimRepository.findById(id(7))).thenReturn(Optional.of(claim));
        when(policyApi.lockForClaimApproval(policy.id())).thenReturn(liability);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(true);
        when(claimRepository.sumApprovedAmount(policy.id(), year.start(), year.end()))
                .thenReturn(new BigDecimal("100000.00"));

        assertThatThrownBy(() -> claimService.updateClaim(id(7), ClaimStatus.APPROVED))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("remaining annual aggregate")
                .hasMessageContaining("50000.00 EUR left");
        verify(claimRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void approvalWithinTheAnnualAggregateLocksThePolicyBeforeSumming() {
        PolicySnapshot liability = withAnnualAggregate("150000.00");
        PolicyYear year = liability.policyYearOf(lossDate);
        Claim claim = reviewClaim(new BigDecimal("50000.00"));
        when(claimRepository.findById(id(7))).thenReturn(Optional.of(claim));
        when(policyApi.lockForClaimApproval(policy.id())).thenReturn(liability);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(true);
        when(claimRepository.sumApprovedAmount(policy.id(), year.start(), year.end()))
                .thenReturn(new BigDecimal("100000.00"));
        when(claimRepository.save(claim)).thenReturn(claim);

        assertThat(claimService.updateClaim(id(7), ClaimStatus.APPROVED).getStatus()).isEqualTo(ClaimStatus.APPROVED);

        // The sum is only meaningful while the policy is locked against concurrent approvals.
        InOrder order = inOrder(policyApi, claimRepository);
        order.verify(policyApi).lockForClaimApproval(policy.id());
        order.verify(claimRepository).sumApprovedAmount(policy.id(), year.start(), year.end());
    }

    @Test
    void policiesWithoutAnnualAggregateDoNotSumPreviousClaims() {
        Claim claim = reviewClaim(new BigDecimal("500.00"));
        when(claimRepository.findById(id(7))).thenReturn(Optional.of(claim));
        when(policyApi.lockForClaimApproval(policy.id())).thenReturn(policy);
        when(policyApi.isCoveredOn(policy.id(), lossDate)).thenReturn(true);
        when(claimRepository.save(claim)).thenReturn(claim);

        claimService.updateClaim(id(7), ClaimStatus.APPROVED);

        verify(claimRepository, never()).sumApprovedAmount(any(), any(), any());
    }

    private PolicySnapshot withClaimTypes(ClaimType first, ClaimType... more) {
        return new PolicySnapshot(policy.id(), policy.customerId(), policy.customerNumber(), policy.customerName(),
                policy.productId(), policy.validFrom(), policy.validTo(), policy.coverageLimit(),
                policy.annualAggregateLimit(), EnumSet.of(first, more));
    }

    private PolicySnapshot withAnnualAggregate(String limit) {
        return new PolicySnapshot(policy.id(), policy.customerId(), policy.customerNumber(), policy.customerName(),
                policy.productId(), policy.validFrom(), policy.validTo(), policy.coverageLimit(),
                Money.eur(new BigDecimal(limit)), policy.coveredClaimTypes());
    }

    private CreateClaimCommand validCommand() {
        return new CreateClaimCommand(policy.id(), lossDate, policy.customerNumber(), ClaimType.AUTO,
                "Parking damage", new BigDecimal("100.00"));
    }

    private Claim reviewClaim(BigDecimal amount) {
        Claim claim = Claim.create(policy.id(), lossDate, ClaimType.AUTO, "Loss", amount);
        claim.transitionTo(ClaimStatus.IN_REVIEW);
        ReflectionTestUtils.setField(claim, "id", id(7));
        return claim;
    }
}
