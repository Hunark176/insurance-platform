package de.hunar.insurance.customerhistory.application;

import de.hunar.insurance.audit.AuditRecord;
import de.hunar.insurance.audit.AuditTrailApi;
import de.hunar.insurance.billing.BillingApi;
import de.hunar.insurance.claim.ClaimApi;
import de.hunar.insurance.customer.CustomerApi;
import de.hunar.insurance.policy.PolicyApi;
import de.hunar.insurance.shared.web.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Collects the identifiers belonging to a customer and reads their audit entries as one history.
 */
@Service
@RequiredArgsConstructor
public class CustomerHistoryService {
    private final CustomerApi customerApi;
    private final PolicyApi policyApi;
    private final ClaimApi claimApi;
    private final BillingApi billingApi;
    private final AuditTrailApi auditTrail;

    /**
     * Returns the entries of the customer and of their policies, claims and billing documents.
     *
     * @param customerId customer identifier
     * @param pageable requested page
     * @return entries, newest first
     * @throws ResourceNotFoundException if the customer does not exist
     */
    @Transactional(readOnly = true)
    public Page<AuditRecord> findHistory(UUID customerId, Pageable pageable) {
        if (!customerApi.exists(customerId)) {
            throw new ResourceNotFoundException("Customer", customerId);
        }
        List<UUID> policyIds = policyApi.findPolicyIdsByCustomer(customerId);
        List<UUID> ids = new ArrayList<>();
        ids.add(customerId);
        ids.addAll(policyIds);
        ids.addAll(claimApi.findClaimIdsByPolicies(policyIds));
        ids.addAll(billingApi.findDocumentIdsByPolicies(policyIds));
        return auditTrail.findHistory(ids.stream().map(UUID::toString).toList(), pageable);
    }
}
