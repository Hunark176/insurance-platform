package de.hunar.insurance.policy.domain;

import de.hunar.insurance.shared.domain.ClaimType;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;

/**
 * Conditions of a product at the moment a policy is issued, in the language of the policy module.
 * They are copied into the policy, so later product changes do not alter existing contracts.
 *
 * @param coverageLimit maximum covered amount per loss
 * @param premium premium for the term
 * @param annualAggregateFactor annual aggregate as a multiple of the coverage limit, or
 *                              {@code null} if only the limit per loss applies
 * @param claimTypes claim types the product covers
 */
public record ProductTerms(BigDecimal coverageLimit, BigDecimal premium, Integer annualAggregateFactor,
                           Set<ClaimType> claimTypes) {

    /** Terms of a product that covers all claim types. */
    public ProductTerms(BigDecimal coverageLimit, BigDecimal premium, Integer annualAggregateFactor) {
        this(coverageLimit, premium, annualAggregateFactor, EnumSet.allOf(ClaimType.class));
    }

    /** @return the maximum total per policy year, or {@code null} without an annual aggregate */
    public BigDecimal annualAggregateLimit() {
        return annualAggregateFactor == null
                ? null
                : coverageLimit.multiply(BigDecimal.valueOf(annualAggregateFactor));
    }
}
