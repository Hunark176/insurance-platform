package de.hunar.insurance.policy.domain;

import de.hunar.insurance.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Term of a policy, both days inclusive. A value object: it has no identity, cannot change and
 * cannot exist in an invalid state.
 *
 * @param validFrom first day of the term
 * @param validTo last day of the term, after {@code validFrom}
 */
@Embeddable
public record CoveragePeriod(
        @Column(name = "valid_from", nullable = false) LocalDate validFrom,
        @Column(name = "valid_to", nullable = false) LocalDate validTo
) {
    public CoveragePeriod {
        Objects.requireNonNull(validFrom, "validFrom must not be null");
        Objects.requireNonNull(validTo, "validTo must not be null");
        if (!validTo.isAfter(validFrom)) {
            throw new DomainException("validTo must be after validFrom");
        }
    }
}
