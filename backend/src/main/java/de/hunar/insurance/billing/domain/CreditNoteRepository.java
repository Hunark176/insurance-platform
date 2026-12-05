package de.hunar.insurance.billing.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CreditNoteRepository extends JpaRepository<CreditNote, UUID> {
    boolean existsByPolicyId(UUID policyId);

    Optional<CreditNote> findByPolicyId(UUID policyId);
}
