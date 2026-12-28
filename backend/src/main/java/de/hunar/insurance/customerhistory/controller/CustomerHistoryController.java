package de.hunar.insurance.customerhistory.controller;

import de.hunar.insurance.customerhistory.application.CustomerHistoryService;
import de.hunar.insurance.customerhistory.dto.CustomerHistoryEntry;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Audit history of one customer across all their records, for administrators. */
@RestController
@RequestMapping("/api/audit-trail/customers")
@RequiredArgsConstructor
public class CustomerHistoryController {
    private final CustomerHistoryService service;

    @GetMapping("/{customerId}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "basicAuth")
    public Page<CustomerHistoryEntry> findForCustomer(
            @PathVariable UUID customerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size
    ) {
        return service.findHistory(customerId, PageRequest.of(page, size))
                .map(entry -> new CustomerHistoryEntry(entry.id(), entry.occurredAt(), entry.actor(),
                        entry.action(), entry.entityType(), entry.entityId(), entry.requestId(), entry.summary()));
    }
}
