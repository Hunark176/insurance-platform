package de.hunar.insurance.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;

/**
 * Module boundary for recording and propagating audit metadata.
 *
 * <p>Writes must participate in the business transaction so an audit entry cannot outlive
 * a rolled-back business change.</p>
 */
public interface AuditTrailApi {
    /**
     * Captures the current authenticated actor and request correlation identifier.
     *
     * @return context to attach to an audit record or propagate with a domain event
     */
    AuditContext captureContext();

    /**
     * Appends an audit record to the current transaction.
     *
     * @param action business action such as {@code CREATED} or {@code STATUS_CHANGED}
     * @param entityType type of affected business entity
     * @param entityId identifier of the affected entity
     * @param summary data-minimized description of the change
     * @param context actor and request context captured at the initiating boundary
     */
    void record(String action, String entityType, String entityId, String summary, AuditContext context);

    /**
     * Reads the entries of several entities as one history, newest first.
     *
     * @param entityIds identifiers of the entities; identifiers are unique across entity types
     * @param pageable requested page; the order is fixed
     * @return matching entries
     */
    Page<AuditRecord> findHistory(Collection<String> entityIds, Pageable pageable);
}
