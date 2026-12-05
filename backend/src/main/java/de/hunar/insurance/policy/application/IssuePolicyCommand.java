package de.hunar.insurance.policy.application;

import java.time.LocalDate;
import java.util.UUID;

/** Input of the use case "issue a policy", independent of the HTTP request format. */
public record IssuePolicyCommand(UUID customerId, UUID productId, LocalDate validFrom, LocalDate validTo) {
}
