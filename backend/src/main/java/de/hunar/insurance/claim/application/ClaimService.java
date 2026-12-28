package de.hunar.insurance.claim.application;

import de.hunar.insurance.claim.ClaimApi;
import de.hunar.insurance.claim.domain.Claim;
import de.hunar.insurance.audit.AuditTrailApi;
import de.hunar.insurance.claim.domain.ClaimRepository;
import de.hunar.insurance.claim.domain.ClaimStatus;
import de.hunar.insurance.claim.events.ClaimApprovedEvent;
import de.hunar.insurance.policy.PolicyApi;
import de.hunar.insurance.policy.PolicySnapshot;
import de.hunar.insurance.policy.PolicyYear;
import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.shared.domain.DomainException;
import de.hunar.insurance.shared.domain.Money;
import de.hunar.insurance.shared.security.CustomerAccessPolicy;
import org.springframework.security.access.AccessDeniedException;
import de.hunar.insurance.shared.web.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.Clock;
import java.util.UUID;

/**
 * Coordinates claim use cases and their policy checks, persistence, audit records, and domain events.
 *
 * <p>Policy-specific business data is obtained through {@link PolicyApi}; this service does not
 * access policy persistence directly.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ClaimService implements ClaimApi {

    private final ClaimRepository claimRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final PolicyApi policyApi;
    private final Clock clock;
    private final AuditTrailApi auditTrail;
    private final CustomerAccessPolicy customerAccess;

    /**
     * Returns a page of claims together with the corresponding policy snapshots.
     *
     * @param pageable requested page and sort order
     * @param policyId optional policy filter; {@code null} returns claims for all policies
     * @return the requested page
     * @throws ResourceNotFoundException if a claim refers to a policy that cannot be resolved
     */
    @Transactional(readOnly = true)
    public Page<ClaimDetails> getClaims(Pageable pageable, UUID policyId) {
        Page<Claim> claims = policyId == null
                ? claimRepository.findAll(pageable)
                : claimRepository.findByPolicyId(policyId, pageable);
        // One batch call for all policies of the page instead of one call per claim.
        Map<UUID, PolicySnapshot> policies = policyApi.getSnapshots(
                        claims.stream().map(Claim::getPolicyId).distinct().toList())
                .stream().collect(Collectors.toMap(PolicySnapshot::id, Function.identity()));
        return claims.map(claim -> new ClaimDetails(claim, requirePolicy(policies, claim.getPolicyId())));
    }

    /**
     * Loads a claim by its identifier.
     *
     * @param id claim identifier
     * @return the persisted claim
     * @throws ResourceNotFoundException if no claim has the given identifier
     */
    @Transactional(readOnly = true)
    public Claim getClaimById(UUID id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim", id));
    }

    /**
     * Loads a claim together with its policy.
     *
     * @param id claim identifier
     * @return the claim and its policy
     * @throws ResourceNotFoundException if the claim or its policy cannot be found
     */
    @Transactional(readOnly = true)
    public ClaimDetails getClaimDetails(UUID id) {
        return withPolicy(getClaimById(id));
    }

    /**
     * Validates coverage and customer ownership before creating and auditing a claim.
     *
     * @param command claim input
     * @return the newly persisted claim and its policy
     * @throws DomainException if the input violates claim or policy business rules
     * @throws ResourceNotFoundException if the referenced policy cannot be found
     * @throws AccessDeniedException if a customer reports a claim for another customer's policy
     */
    public ClaimDetails createClaim(CreateClaimCommand command) {
        if (command == null || command.policyId() == null) {
            throw new DomainException("Policy is required to report a claim");
        }
        if (command.occurredOn() == null || command.occurredOn().isAfter(LocalDate.now(clock))) {
            throw new DomainException("Loss date must be today or in the past");
        }
        if (command.amount() == null || command.amount().signum() <= 0) {
            throw new DomainException("Claim amount must be greater than zero");
        }
        PolicySnapshot policy = policyApi.getSnapshot(command.policyId());
        // Object-level authorization: a customer may only report claims for their own policies.
        if (!customerAccess.canActFor(policy.customerNumber())) {
            throw new AccessDeniedException("Customers may only report claims for their own policies");
        }
        if (!policy.customerNumber().equals(command.customerNumber())) {
            throw new DomainException("Customer does not match the supplied policy");
        }
        requireClaimTypeCovered(policy, command.claimType());
        if (!policyApi.isCoveredOn(command.policyId(), command.occurredOn())) {
            throw new DomainException("Policy did not provide coverage on the date of loss");
        }
        Claim claim = Claim.create(command.policyId(), command.occurredOn(), command.claimType(),
                command.description(), command.amount());
        Claim saved = claimRepository.save(claim);
        auditTrail.record("CREATED", "CLAIM", saved.getId().toString(), "status=RECEIVED",
                auditTrail.captureContext());
        log.info("Claim created: claimId={} policyId={} status={}",
                saved.getId(), saved.getPolicyId(), saved.getStatus());
        return new ClaimDetails(saved, policy);
    }

    /**
     * Changes a claim's status and publishes a claim-approved event when appropriate.
     *
     * <p>Approval additionally requires active coverage on the loss date and an amount
     * within the policy coverage limit.</p>
     *
     * @param id claim identifier
     * @param newStatus requested status
     * @return the updated persisted claim
     * @throws ResourceNotFoundException if the claim or its policy cannot be found
     * @throws DomainException if the transition is not allowed or approval violates coverage rules
     */
    public Claim updateClaim(UUID id, ClaimStatus newStatus) {
        Claim claim = getClaimById(id);
        ClaimStatus previousStatus = claim.getStatus();
        // Fail fast on invalid transitions before querying the policy module.
        claim.assertCanTransitionTo(newStatus);
        if (newStatus == ClaimStatus.APPROVED) {
            // Lock the policy first: concurrent approvals for the same policy then run one after
            // another, and each one sees the amounts approved by the others.
            PolicySnapshot policy = policyApi.lockForClaimApproval(claim.getPolicyId());
            // Claims reported before the claim type check existed may not match their policy.
            requireClaimTypeCovered(policy, claim.getClaimType());
            boolean covered = policyApi.isCoveredOn(claim.getPolicyId(), claim.getOccurredOn());
            // The policy module supplies the facts; the Claim aggregate enforces the rules.
            claim.approve(policy.coverageLimit().amount(), covered,
                    covered ? remainingAnnualAggregate(policy, claim.getOccurredOn()) : null);
        } else {
            claim.transitionTo(newStatus);
        }
        Claim saved = claimRepository.save(claim);
        auditTrail.record("STATUS_CHANGED", "CLAIM", saved.getId().toString(),
                "from=" + previousStatus + ",to=" + newStatus, auditTrail.captureContext());
        log.info("Claim status changed: claimId={} policyId={} fromStatus={} toStatus={}",
                saved.getId(), saved.getPolicyId(), previousStatus, newStatus);
        if (newStatus == ClaimStatus.APPROVED) {
            eventPublisher.publishEvent(new ClaimApprovedEvent(saved.getId(),
                    saved.getPolicyId(),
                    Money.eur(saved.getAmount()),
                    auditTrail.captureContext()));
            log.info("Claim approved event published: claimId={} policyId={}",
                    saved.getId(), saved.getPolicyId());
        }
        return saved;
    }

    /**
     * Updates a claim status and returns the claim together with its policy.
     *
     * @param id claim identifier
     * @param newStatus requested status
     * @return the updated claim and its policy
     * @throws ResourceNotFoundException if the claim or its policy cannot be found
     * @throws DomainException if a business rule rejects the update
     */
    public ClaimDetails changeStatus(UUID id, ClaimStatus newStatus) {
        return withPolicy(updateClaim(id, newStatus));
    }

    private static void requireClaimTypeCovered(PolicySnapshot policy, ClaimType claimType) {
        if (claimType != null && !policy.coversClaimType(claimType)) {
            throw new DomainException("Policy does not cover claims of type " + claimType);
        }
    }

    /**
     * Calculates how much of the annual aggregate is still available in the policy year of the
     * loss. Claims count towards the year of their loss date, not of their approval.
     *
     * @return the remaining amount, or {@code null} if the policy has no annual aggregate
     */

    private BigDecimal remainingAnnualAggregate(PolicySnapshot policy, LocalDate lossDate) {
        return policy.annualAggregate()
                .map(limit -> {
                    PolicyYear year = policy.policyYearOf(lossDate);
                    BigDecimal alreadyApproved = claimRepository.sumApprovedAmount(
                            policy.id(), year.start(), year.end());
                    return limit.amount().subtract(alreadyApproved);
                })
                .orElse(null);
    }

    private ClaimDetails withPolicy(Claim claim) {
        return new ClaimDetails(claim, policyApi.getSnapshot(claim.getPolicyId()));
    }

    private PolicySnapshot requirePolicy(Map<UUID, PolicySnapshot> policies, UUID policyId) {
        PolicySnapshot policy = policies.get(policyId);
        if (policy == null) {
            throw new ResourceNotFoundException("Policy", policyId);
        }
        return policy;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findClaimIdsByPolicies(Collection<UUID> policyIds) {
        return claimRepository.findByPolicyIdIn(policyIds).stream().map(Claim::getId).toList();
    }
}
