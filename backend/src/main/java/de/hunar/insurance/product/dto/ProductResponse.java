package de.hunar.insurance.product.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(UUID id, String code, String name, BigDecimal coverageLimit, BigDecimal premium,
                              boolean active, Integer annualAggregateFactor) {
}
