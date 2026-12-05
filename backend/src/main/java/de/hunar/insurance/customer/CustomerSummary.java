package de.hunar.insurance.customer;

import java.util.UUID;

/**
 * Minimal customer data shared across module boundaries.
 *
 * @param id persistent customer identifier
 * @param customerNumber externally visible customer number
 * @param displayName customer name suitable for display
 */
public record CustomerSummary(UUID id, String customerNumber, String displayName, boolean active) {
}
