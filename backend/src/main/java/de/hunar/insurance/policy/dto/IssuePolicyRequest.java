package de.hunar.insurance.policy.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record IssuePolicyRequest(@NotNull UUID customerId, @NotNull UUID productId,
                                 @NotNull LocalDate validFrom, @NotNull @Future LocalDate validTo) {
}
