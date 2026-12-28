package de.hunar.insurance.billing.application;

import de.hunar.insurance.billing.BillingApi;
import de.hunar.insurance.billing.domain.CreditNote;
import de.hunar.insurance.billing.domain.Invoice;
import de.hunar.insurance.billing.domain.InvoiceRepository;
import de.hunar.insurance.billing.domain.Payout;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import de.hunar.insurance.audit.AuditTrailApi;
import de.hunar.insurance.billing.domain.CreditNoteRepository;
import de.hunar.insurance.billing.domain.PayoutRepository;
import de.hunar.insurance.shared.web.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import java.util.UUID;

/**
 * Provides billing read operations and controlled payout status transitions.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BillingService implements BillingApi {
    private final PayoutRepository payoutRepository;
    private final InvoiceRepository invoiceRepository;
    private final CreditNoteRepository creditNoteRepository;
    private final AuditTrailApi auditTrail;

    /**
     * Lists one page of payouts.
     *
     * @param pageable requested page and sort order
     * @return the requested page
     */
    @Transactional(readOnly = true)
    public Page<Payout> findPayouts(Pageable pageable) {
        return payoutRepository.findAll(pageable);
    }

    /**
     * Lists one page of credit notes created after policy cancellations.
     *
     * @param pageable requested page and sort order
     * @return the requested page
     */
    @Transactional(readOnly = true)
    public Page<CreditNote> findCreditNotes(Pageable pageable) {
        return creditNoteRepository.findAll(pageable);
    }

    /**
     * Marks a newly created payout as executed and records the status transition.
     *
     * @param id payout identifier
     * @return the updated payout
     * @throws ResourceNotFoundException if the payout does not exist
     * @throws de.hunar.insurance.shared.domain.DomainException if the payout is not in the {@code CREATED} state
     */
    @Transactional
    public Payout markPaid(UUID id) {
        var payout = payoutRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payout", id));
        var previousStatus = payout.getStatus();
        payout.markPaid();
        var paidPayout = payoutRepository.save(payout);
        auditTrail.record("STATUS_CHANGED", "PAYOUT", id.toString(),
                "from=" + previousStatus + ",to=" + paidPayout.getStatus(), auditTrail.captureContext());
        log.info("Payout status changed: payoutId={} claimId={} fromStatus={} toStatus={}",
                id, paidPayout.getClaimId(), previousStatus, paidPayout.getStatus());
        return paidPayout;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findDocumentIdsByPolicies(Collection<UUID> policyIds) {
        return Stream.of(
                        invoiceRepository.findByPolicyIdIn(policyIds).stream().map(Invoice::getId),
                        payoutRepository.findByPolicyIdIn(policyIds).stream().map(Payout::getId),
                        creditNoteRepository.findByPolicyIdIn(policyIds).stream().map(CreditNote::getId))
                .flatMap(ids -> ids)
                .toList();
    }
}
