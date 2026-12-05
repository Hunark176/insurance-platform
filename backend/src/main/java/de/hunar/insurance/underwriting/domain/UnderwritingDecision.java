package de.hunar.insurance.underwriting.domain;

import java.util.UUID;

public record UnderwritingDecision(UUID customerId, UUID productId, boolean eligible, String reason) {
}
