package de.hunar.insurance.product.application;

import java.math.BigDecimal;

/** Input of the use case "create a product", independent of the HTTP request format. */
public record CreateProductCommand(String code, String name, BigDecimal coverageLimit, BigDecimal premium,
                                   Integer annualAggregateFactor) {
}
