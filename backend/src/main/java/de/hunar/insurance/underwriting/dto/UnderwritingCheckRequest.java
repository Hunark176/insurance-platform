package de.hunar.insurance.underwriting.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record UnderwritingCheckRequest(@NotNull UUID customerId, @NotNull UUID productId) {
}
