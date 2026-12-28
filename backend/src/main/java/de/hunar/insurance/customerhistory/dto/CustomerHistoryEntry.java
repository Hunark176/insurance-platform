package de.hunar.insurance.customerhistory.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

public record CustomerHistoryEntry(
        UUID id,
        Instant occurredAt,
        String actor,
        String action,
        String entityType,
        String entityId,
        @Schema(types = {"string", "null"}) String requestId,
        String summary
) {
}
