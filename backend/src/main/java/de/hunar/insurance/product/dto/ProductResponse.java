package de.hunar.insurance.product.dto;

import de.hunar.insurance.shared.domain.ClaimType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProductResponse(UUID id, String code, String name, BigDecimal coverageLimit, BigDecimal premium,
                              boolean active, Integer annualAggregateFactor, List<ClaimType> claimTypes) {
}
