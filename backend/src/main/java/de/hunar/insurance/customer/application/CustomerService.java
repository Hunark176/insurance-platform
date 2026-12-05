package de.hunar.insurance.customer.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import de.hunar.insurance.audit.AuditTrailApi;
import de.hunar.insurance.customer.CustomerApi;
import de.hunar.insurance.customer.CustomerSummary;
import de.hunar.insurance.customer.domain.Customer;
import de.hunar.insurance.customer.domain.CustomerRepository;
import de.hunar.insurance.shared.web.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/**
 * Implements customer use cases and exposes customer summaries to collaborating modules.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerService implements CustomerApi {
    private final CustomerRepository repository;
    private final AuditTrailApi auditTrail;

    /**
     * Creates a customer, records the business action, and returns its API representation.
     *
     * @param command validated customer details
     * @return the newly created customer
     */
    @Transactional
    public Customer create(CreateCustomerCommand command) {
        Customer customer = repository.save(
                new Customer(command.customerNumber(), command.displayName(), command.email()));
        auditTrail.record("CREATED", "CUSTOMER", customer.getId().toString(),
                "customer created", auditTrail.captureContext());
        log.info("Customer created: customerId={}", customer.getId());
        return customer;
    }

    /**
     * Lists one page of customers for authorized staff workflows.
     *
     * @param pageable requested page and sort order
     * @return the requested page
     */
    @Transactional(readOnly = true)
    public Page<Customer> findPage(Pageable pageable) {
        return repository.findAll(pageable);
    }

    /**
     * Resolves the customer-module contract by persistent identifier.
     *
     * @param id customer identifier
     * @return minimal customer summary
     * @throws ResourceNotFoundException if no customer has the given identifier
     */
    @Override
    @Transactional(readOnly = true)
    public CustomerSummary findById(UUID id) {
        return summary(repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer", id)));
    }

    /**
     * Resolves several customers with one {@code IN} query.
     *
     * @param ids customer identifiers; duplicates are ignored
     * @return summaries for the customers found
     */
    @Override
    @Transactional(readOnly = true)
    public List<CustomerSummary> findByIds(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return repository.findAllById(new HashSet<>(ids)).stream().map(CustomerService::summary).toList();
    }

    /**
     * Resolves the customer-module contract by customer number.
     *
     * @param number customer number
     * @return minimal customer summary
     * @throws ResourceNotFoundException if no customer has the given number
     */
    @Override
    @Transactional(readOnly = true)
    public CustomerSummary findByNumber(String number) {
        return summary(repository.findByCustomerNumber(number)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", number)));
    }

    /**
     * Checks customer existence without loading the complete customer record.
     *
     * @param id customer identifier
     * @return whether the customer exists
     */
    @Override
    @Transactional(readOnly = true)
    public boolean exists(UUID id) {
        return repository.existsById(id);
    }

    private static CustomerSummary summary(Customer customer) {
        return new CustomerSummary(customer.getId(), customer.getCustomerNumber(), customer.getDisplayName(),
                customer.isActive());
    }
}
