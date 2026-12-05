package de.hunar.insurance.claim.events;

import de.hunar.insurance.shared.domain.Money;
import de.hunar.insurance.audit.AuditContext;
import java.util.UUID;

/**
 * Published after a claim is approved so downstream modules can create a payout.
 *
 * @param claimId approved claim identifier
 * @param policyId policy associated with the claim
 * @param amount approved payout amount
 * @param auditContext actor and request metadata from the approval request
 */
public record ClaimApprovedEvent(UUID claimId, UUID policyId, Money amount, AuditContext auditContext) {
    public ClaimApprovedEvent(UUID claimId, UUID policyId, Money amount) {
        this(claimId, policyId, amount, null);
    }
}
