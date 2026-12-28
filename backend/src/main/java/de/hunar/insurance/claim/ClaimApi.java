package de.hunar.insurance.claim;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Public claim-module contract for other application modules. */
public interface ClaimApi {
    /**
     * Lists the identifiers of all claims reported for the supplied policies.
     *
     * @param policyIds policy identifiers
     * @return claim identifiers; empty if there are none
     */
    List<UUID> findClaimIdsByPolicies(Collection<UUID> policyIds);
}
