package de.hunar.insurance.billing.dto;

import de.hunar.insurance.billing.domain.PayoutStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record PayoutResponse(UUID id, UUID claimId, UUID policyId, BigDecimal amount, String currency,
                             PayoutStatus status) {
}
