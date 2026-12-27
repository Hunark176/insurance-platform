package de.hunar.insurance.product;

import de.hunar.insurance.shared.domain.ClaimType;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Product terms shared with other modules, without exposing the product entity.
 *
 * @param id persistent product identifier
 * @param code unique product code
 * @param name display name
 * @param coverageLimit maximum covered amount
 * @param premium default premium
 * @param active whether the product can currently be issued
 * @param annualAggregateFactor annual aggregate as multiple of the coverage limit; {@code null} = per-loss limit only
 * @param claimTypes claim types the product covers
 */
public record ProductSummary(UUID id, String code, String name, BigDecimal coverageLimit, BigDecimal premium,
                             boolean active, Integer annualAggregateFactor, Set<ClaimType> claimTypes) {

    /**
     * Creates a summary of a product that covers all claim types.
     */
    public ProductSummary(UUID id, String code, String name, BigDecimal coverageLimit, BigDecimal premium,
                          boolean active, Integer annualAggregateFactor) {
        this(id, code, name, coverageLimit, premium, active, annualAggregateFactor,
                EnumSet.allOf(ClaimType.class));
    }
}
