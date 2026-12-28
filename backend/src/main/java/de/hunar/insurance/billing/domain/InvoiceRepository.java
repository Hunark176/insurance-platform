package de.hunar.insurance.billing.domain;

import java.util.List;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    boolean existsByPolicyId(UUID policyId);

    List<Invoice> findByPolicyIdIn(Collection<UUID> policyIds);
}
