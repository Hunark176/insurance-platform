package de.hunar.insurance.customer.mapper;

import de.hunar.insurance.customer.CustomerSummary;
import de.hunar.insurance.customer.application.CreateCustomerCommand;
import de.hunar.insurance.customer.domain.Customer;
import de.hunar.insurance.customer.dto.CreateCustomerRequest;
import de.hunar.insurance.shared.web.PageResponse;
import org.springframework.data.domain.Page;
import de.hunar.insurance.customer.dto.CustomerResponse;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {
    public CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getCustomerNumber(), customer.getDisplayName(),
                customer.getEmail(), customer.isActive());
    }

    public CreateCustomerCommand toCommand(CreateCustomerRequest request) {
        return new CreateCustomerCommand(request.customerNumber(), request.displayName(), request.email());
    }

    public PageResponse<CustomerResponse> toPageResponse(Page<Customer> page) {
        return PageResponse.of(page, page.getContent().stream().map(this::toResponse).toList());
    }

    /** Public single lookup: only the data other modules may see, so no email address. */
    public CustomerResponse toPublicResponse(CustomerSummary summary) {
        return new CustomerResponse(summary.id(), summary.customerNumber(), summary.displayName(), null, summary.active());
    }
}
