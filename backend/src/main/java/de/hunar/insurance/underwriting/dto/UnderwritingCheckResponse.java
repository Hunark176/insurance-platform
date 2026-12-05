package de.hunar.insurance.underwriting.dto;

import java.util.UUID;

public record UnderwritingCheckResponse(UUID customerId, UUID productId, boolean eligible, String reason) {
}
