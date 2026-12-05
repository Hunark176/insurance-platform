package de.hunar.insurance.policy.application;

import de.hunar.insurance.customer.CustomerSummary;
import de.hunar.insurance.policy.domain.Policy;
import de.hunar.insurance.product.ProductSummary;

/** A policy together with the customer and product data owned by other modules. */
public record PolicyDetails(Policy policy, CustomerSummary customer, ProductSummary product) {
}
