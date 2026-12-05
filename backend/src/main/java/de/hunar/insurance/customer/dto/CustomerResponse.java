package de.hunar.insurance.customer.dto;

import java.util.UUID;

public record CustomerResponse(UUID id, String customerNumber, String displayName, String email, boolean active) {
}
