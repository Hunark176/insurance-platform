package de.hunar.insurance.audit;

import java.time.Instant;
import java.util.UUID;

/** Read-only view of an audit entry for other modules. */
public record AuditRecord(
        UUID id,
        Instant occurredAt,
        String actor,
        String action,
        String entityType,
        String entityId,
        String requestId,
        String summary
) {
}
