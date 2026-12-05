package de.hunar.insurance.claim.mapper;

import de.hunar.insurance.claim.application.ClaimDetails;
import de.hunar.insurance.claim.application.CreateClaimCommand;
import de.hunar.insurance.claim.domain.Claim;
import de.hunar.insurance.claim.dto.ClaimPageResponse;
import de.hunar.insurance.claim.dto.ClaimResponse;
import de.hunar.insurance.claim.dto.CreateClaimRequest;
import de.hunar.insurance.policy.PolicySnapshot;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

/** Translates between the HTTP representation of claims and the application layer. */
@Component
public class ClaimMapper {
    public CreateClaimCommand toCommand(CreateClaimRequest request) {
        return new CreateClaimCommand(
                request.policyId(),
                request.occurredOn(),
                request.customerNumber(),
                request.claimType(),
                request.description(),
                request.amount()
        );
    }

    public ClaimResponse toResponse(ClaimDetails details) {
        Claim claim = details.claim();
        PolicySnapshot policy = details.policy();
        return new ClaimResponse(claim.getId(), policy.id(), policy.customerNumber(), policy.customerName(),
                claim.getClaimType().name(), claim.getDescription(), claim.getAmount(), claim.getStatus(),
                claim.getCreatedAt(), claim.getOccurredOn());
    }

    public ClaimPageResponse toPageResponse(Page<ClaimDetails> page) {
        return new ClaimPageResponse(page.getContent().stream().map(this::toResponse).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(),
                page.isFirst(), page.isLast());
    }
}
