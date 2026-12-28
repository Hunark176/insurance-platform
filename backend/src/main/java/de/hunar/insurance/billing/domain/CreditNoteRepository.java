package de.hunar.insurance.billing.domain;

import java.util.List;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CreditNoteRepository extends JpaRepository<CreditNote, UUID> {
    boolean existsByPolicyId(UUID policyId);

    Optional<CreditNote> findByPolicyId(UUID policyId);

    List<CreditNote> findByPolicyIdIn(Collection<UUID> policyIds);
}
