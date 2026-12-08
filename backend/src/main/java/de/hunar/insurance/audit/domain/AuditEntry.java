package de.hunar.insurance.audit.domain;

import de.hunar.insurance.shared.domain.GeneratedUuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PreRemove;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "audit_entries",
        // Mirrors Flyway V12; see Claim for why the indexes are declared here as well.
        indexes = @Index(name = "idx_audit_entity_time",
                columnList = "entity_type, entity_id, occurred_at desc")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditEntry {
    @Id
    @GeneratedUuidV7
    private UUID id;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(nullable = false, length = 100, updatable = false)
    private String actor;

    @Column(nullable = false, length = 40, updatable = false)
    private String action;

    @Column(name = "entity_type", nullable = false, length = 40, updatable = false)
    private String entityType;

    @Column(name = "entity_id", nullable = false, length = 100, updatable = false)
    private String entityId;

    @Column(name = "request_id", length = 36, updatable = false)
    private String requestId;

    @Column(length = 500, updatable = false)
    private String summary;

    public AuditEntry(
            Instant occurredAt,
            String actor,
            String action,
            String entityType,
            String entityId,
            String requestId,
            String summary
    ) {
        this.occurredAt = occurredAt;
        this.actor = actor;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.requestId = requestId;
        this.summary = summary;
    }

    @PreUpdate
    @PreRemove
    private void preventMutation() {
        throw new UnsupportedOperationException("Audit entries are append-only");
    }
}
