package de.hunar.insurance.policy;

import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.shared.domain.Money;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable policy information shared with another module.
 *
 * @param id persistent policy identifier
 * @param customerId identifier of the insured customer
 * @param customerNumber customer reference suitable for display or validation
 * @param customerName customer display name
 * @param productId identifier of the issued product
 * @param validFrom first date of the policy term
 * @param validTo last date of the policy term (inclusive)
 * @param coverageLimit maximum amount covered per loss
 * @param annualAggregateLimit maximum total for all losses of one policy year, or {@code null}
 *                             if only the per-loss limit applies
 * @param coveredClaimTypes claim types the policy covers
 */
public record PolicySnapshot(
        UUID id,
        UUID customerId,
        String customerNumber,
        String customerName,
        UUID productId,
        LocalDate validFrom,
        LocalDate validTo,
        Money coverageLimit,
        Money annualAggregateLimit,
        Set<ClaimType> coveredClaimTypes
) {
    /**
     * @param claimType type of a reported loss
     * @return whether the policy covers losses of this type
     */
    public boolean coversClaimType(ClaimType claimType) {
        return coveredClaimTypes.contains(claimType);
    }

    /**
     * @return the annual aggregate limit, if the policy has one
     */
    public Optional<Money> annualAggregate() {
        return Optional.ofNullable(annualAggregateLimit);
    }

    /**
     * @param date date within or after the start of the term, typically a loss date
     * @return the policy year containing the date
     */
    public PolicyYear policyYearOf(LocalDate date) {
        return PolicyYear.containing(validFrom, date);
    }
}
