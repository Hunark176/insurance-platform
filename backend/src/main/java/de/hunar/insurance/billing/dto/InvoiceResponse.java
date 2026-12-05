package de.hunar.insurance.billing.dto;

import de.hunar.insurance.billing.domain.InvoiceStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record InvoiceResponse(UUID id, UUID policyId, UUID customerId, BigDecimal amount, String currency,
                              InvoiceStatus status) {
}
