package de.hunar.insurance.audit.mapper;

import de.hunar.insurance.audit.domain.AuditEntry;
import de.hunar.insurance.audit.dto.AuditEntryResponse;
import org.springframework.stereotype.Component;

@Component
public class AuditEntryMapper {
    public AuditEntryResponse toResponse(AuditEntry entry) {
        return new AuditEntryResponse(entry.getId(), entry.getOccurredAt(), entry.getActor(), entry.getAction(),
                entry.getEntityType(), entry.getEntityId(), entry.getRequestId(), entry.getSummary());
    }
}
