package de.hunar.insurance.claim.application;

import de.hunar.insurance.shared.domain.ClaimType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Input of the use case "report a claim". It is independent of HTTP and JSON, so any inbound
 * channel can use it; the web layer builds it from its request DTO.
 *
 * @param policyId policy the loss is reported for
 * @param occurredOn date of the loss
 * @param customerNumber customer who reports the loss; must own the policy
 * @param claimType category of the loss
 * @param description optional description
 * @param amount reported amount
 */
public record CreateClaimCommand(
        UUID policyId,
        LocalDate occurredOn,
        String customerNumber,
        ClaimType claimType,
        String description,
        BigDecimal amount
) {
}
