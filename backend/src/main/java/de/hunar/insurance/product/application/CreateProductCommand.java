package de.hunar.insurance.product.application;

import de.hunar.insurance.shared.domain.ClaimType;

import java.math.BigDecimal;
import java.util.Set;

/** Input of the use case "create a product", independent of the HTTP request format. */
public record CreateProductCommand(String code, String name, BigDecimal coverageLimit, BigDecimal premium,
                                   Integer annualAggregateFactor, Set<ClaimType> claimTypes) {
}
