package de.hunar.insurance.billing.domain;

import java.util.List;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface PayoutRepository extends JpaRepository<Payout, UUID> {
    boolean existsByClaimId(UUID claimId);

    List<Payout> findByPolicyIdIn(Collection<UUID> policyIds);
}
