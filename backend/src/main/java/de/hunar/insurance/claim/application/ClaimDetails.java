package de.hunar.insurance.claim.application;

import de.hunar.insurance.claim.domain.Claim;
import de.hunar.insurance.policy.PolicySnapshot;

/**
 * Result of the claim use cases: a claim together with the facts of its policy. How this is
 * presented to a caller is decided by the inbound layer.
 */
public record ClaimDetails(Claim claim, PolicySnapshot policy) {
}
