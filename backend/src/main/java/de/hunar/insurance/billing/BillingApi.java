package de.hunar.insurance.billing;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Public billing-module contract for other application modules. */
public interface BillingApi {
    /**
     * Lists the identifiers of all invoices, payouts and credit notes of the supplied policies.
     *
     * @param policyIds policy identifiers
     * @return document identifiers; empty if there are none
     */
    List<UUID> findDocumentIdsByPolicies(Collection<UUID> policyIds);
}
