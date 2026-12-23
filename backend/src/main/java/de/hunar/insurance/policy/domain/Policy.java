package de.hunar.insurance.policy.domain;

import de.hunar.insurance.shared.domain.GeneratedUuidV7;
import de.hunar.insurance.policy.PolicyYear;
import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.shared.domain.DomainException;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Represents coverage issued to a customer for a product over a fixed date range.
 *
 * <p>The term is exclusive at the end: {@code validTo} must be after {@code validFrom}.
 * Updates are protected from lost writes by optimistic locking.</p>
 */
@Entity
@Table(
        name = "policies",
        // Mirrors Flyway V3; see Claim for why the indexes are declared here as well.
        indexes = {
                @Index(name = "idx_policies_customer_id", columnList = "customer_id"),
                @Index(name = "idx_policies_product_id", columnList = "product_id"),
                @Index(name = "idx_policies_status", columnList = "status")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Policy {
    @Id
    @GeneratedUuidV7
    private UUID id;
    @NotNull
    @Column(name = "customer_id", nullable = false)
    private UUID customerId;
    @NotNull
    @Column(name = "product_id", nullable = false)
    private UUID productId;
    @NotNull
    @Embedded
    private CoveragePeriod term;
    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 17, fraction = 2)
    @Column(name = "coverage_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal coverageLimit;
    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 17, fraction = 2)
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal premium;

    /**
     * Maximum total paid for all losses of one policy year, copied from the product terms at
     * issuance like the coverage limit; {@code null} means only the per-loss limit applies.
     */
    @Digits(integer = 17, fraction = 2)
    @Column(name = "annual_aggregate_limit", precision = 19, scale = 2)
    private BigDecimal annualAggregateLimit;

    /**
     * Claim types covered by this policy, copied from the product at issuance like the
     * coverage limit, so later product changes do not alter existing contracts.
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "policy_claim_types", joinColumns = @JoinColumn(name = "policy_id"))
    @Column(name = "claim_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    @Fetch(FetchMode.SUBSELECT)
    private Set<ClaimType> claimTypes = EnumSet.noneOf(ClaimType.class);

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PolicyStatus status;

    /**
     * Last covered day of a cancelled policy; {@code null} while the policy is not cancelled.
     */
    @Column(name = "cancelled_on")
    private LocalDate cancelledOn;

    @Version
    @Column(nullable = false)
    private long version;

    /**
     * Creates an active policy without an annual aggregate.
     *
     * @see #Policy(UUID, UUID, LocalDate, LocalDate, BigDecimal, BigDecimal, BigDecimal)
     */
    public Policy(UUID customerId, UUID productId, LocalDate validFrom, LocalDate validTo,
                  BigDecimal coverageLimit, BigDecimal premium) {
        this(customerId, productId, validFrom, validTo, coverageLimit, premium, null);
    }

    /**
     * Creates a policy in the active state.
     *
     * @param customerId customer receiving the coverage
     * @param productId product whose terms are copied to the policy
     * @param validFrom first date of the policy term
     * @param validTo last date of the policy term (inclusive)
     * @param coverageLimit maximum covered amount per loss
     * @param premium policy premium
     * @param annualAggregateLimit maximum total per policy year, or {@code null}
     * @throws NullPointerException if a required value is {@code null}
     * @throws DomainException if identifiers, dates, or monetary values are invalid, or
     *                                  the annual aggregate is below the per-loss limit
     */
    public Policy(UUID customerId, UUID productId, LocalDate validFrom, LocalDate validTo,
                  BigDecimal coverageLimit, BigDecimal premium, BigDecimal annualAggregateLimit) {
        this(customerId, productId, validFrom, validTo, coverageLimit, premium, annualAggregateLimit,
                EnumSet.allOf(ClaimType.class));
    }

    /**
     * Creates a policy in the active state that covers the given claim types.
     *
     * @param customerId customer receiving the coverage
     * @param productId product whose terms are copied to the policy
     * @param validFrom first date of the policy term
     * @param validTo last date of the policy term (inclusive)
     * @param coverageLimit maximum covered amount per loss
     * @param premium policy premium
     * @param annualAggregateLimit maximum total per policy year, or {@code null}
     * @param claimTypes claim types covered by the policy, at least one
     * @throws NullPointerException if a required value is {@code null}
     * @throws DomainException if identifiers, dates, monetary values or claim types are invalid, or
     *                         the annual aggregate is below the per-loss limit
     */
    public Policy(UUID customerId, UUID productId, LocalDate validFrom, LocalDate validTo,
                  BigDecimal coverageLimit, BigDecimal premium, BigDecimal annualAggregateLimit,
                  Set<ClaimType> claimTypes) {
        if (claimTypes == null || claimTypes.isEmpty() || claimTypes.stream().anyMatch(Objects::isNull)) {
            throw new DomainException("claimTypes must contain at least one claim type");
        }
        this.claimTypes = EnumSet.copyOf(claimTypes);
        this.customerId = Objects.requireNonNull(customerId, "customerId must not be null");
        this.productId = Objects.requireNonNull(productId, "productId must not be null");
        this.term = new CoveragePeriod(validFrom, validTo);
        this.coverageLimit = requireAmount(coverageLimit, "coverageLimit", true);
        this.premium = requireAmount(premium, "premium", false);
        if (annualAggregateLimit != null) {
            requireAmount(annualAggregateLimit, "annualAggregateLimit", true);
            if (annualAggregateLimit.compareTo(this.coverageLimit) < 0) {
                throw new DomainException("annualAggregateLimit must not be below the coverage limit");
            }
        }
        this.annualAggregateLimit = annualAggregateLimit;
        this.status = PolicyStatus.ACTIVE;
    }

    /**
     * Issues a new policy under the current conditions of a product.
     *
     * @param customerId customer receiving the coverage
     * @param productId product the conditions belong to
     * @param term term of the policy
     * @param terms product conditions to copy into the policy
     * @return a new, unsaved, active policy
     * @throws DomainException if identifiers or monetary values are invalid
     */
    public static Policy issue(UUID customerId, UUID productId, CoveragePeriod term, ProductTerms terms) {
        Objects.requireNonNull(term, "term must not be null");
        Objects.requireNonNull(terms, "terms must not be null");
        return new Policy(customerId, productId, term.validFrom(), term.validTo(), terms.coverageLimit(),
                terms.premium(), terms.annualAggregateLimit(), terms.claimTypes());
    }

    /**
     * @param claimType type of a reported loss
     * @return whether this policy covers losses of the given type
     */
    public boolean coversClaimType(ClaimType claimType) {
        return claimTypes.contains(claimType);
    }

    /** @return first day of the term */
    public LocalDate getValidFrom() {
        return term.validFrom();
    }

    /** @return last day of the term (inclusive) */
    public LocalDate getValidTo() {
        return term.validTo();
    }

    /**
     * Returns the policy year that contains the given date. Policy years start on the
     * anniversary of {@link #getValidFrom()}; a leap-day start falls back to 28 February.
     *
     * @param date date within or after the start of the term
     * @return first and last day (inclusive) of that policy year
     * @throws DomainException if the date lies before the start of the term
     */
    public PolicyYear policyYearOf(LocalDate date) {
        return PolicyYear.containing(getValidFrom(), date);
    }

    /**
     * Cancels an active policy with effect from the end of {@code effectiveOn}.
     *
     * <p>Follows the loss-occurrence principle: losses that occurred up to and including
     * {@code effectiveOn} remain covered and can still be reported and settled after the
     * cancellation; later losses are not covered. A cancellation therefore never removes
     * coverage retroactively. Cancelling before the term starts means the policy never
     * provides coverage.</p>
     *
     * @param effectiveOn last covered day
     * @param today current date, used to reject retroactive cancellations
     * @throws DomainException if the policy is not active, the date lies in the past or after
     *                         the end of the term
     */
    public void cancel(LocalDate effectiveOn, LocalDate today) {
        Objects.requireNonNull(effectiveOn, "effectiveOn must not be null");
        Objects.requireNonNull(today, "today must not be null");
        if (status != PolicyStatus.ACTIVE) {
            throw new DomainException("Only an active policy can be cancelled");
        }
        if (effectiveOn.isBefore(today)) {
            throw new DomainException("A policy cannot be cancelled retroactively");
        }
        if (effectiveOn.isAfter(getValidTo())) {
            throw new DomainException("The cancellation date must not be after the end of the policy term");
        }
        status = PolicyStatus.CANCELLED;
        cancelledOn = effectiveOn;
    }

    /**
     * Returns the last day on which losses are covered: the end of the term, or the
     * cancellation date if the policy was cancelled earlier.
     *
     * @return last covered day (inclusive)
     */
    public LocalDate getCoverageEndsOn() {
        return cancelledOn != null && cancelledOn.isBefore(getValidTo()) ? cancelledOn : getValidTo();
    }

    /**
     * Checks whether a loss on the given date is covered (loss-occurrence principle).
     *
     * <p>Only the date matters, not the current status: a cancelled or expired policy still
     * covers losses that occurred while it was in force.</p>
     *
     * @param lossDate date on which the loss occurred
     * @return {@code true} if the date lies within the coverage period, both ends inclusive
     */
    public boolean covers(LocalDate lossDate) {
        Objects.requireNonNull(lossDate, "lossDate must not be null");
        return !lossDate.isBefore(getValidFrom()) && !lossDate.isAfter(getCoverageEndsOn());
    }

    private static BigDecimal requireAmount(BigDecimal value, String field, boolean mustBePositive) {
        if (value == null || (mustBePositive ? value.signum() <= 0 : value.signum() < 0)
                || value.scale() > 2 || value.precision() - value.scale() > 17) {
            throw new DomainException(field + " must fit a decimal with at most 2 decimal places");
        }
        return value;
    }
}
