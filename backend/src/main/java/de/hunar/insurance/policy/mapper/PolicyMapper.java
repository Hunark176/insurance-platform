package de.hunar.insurance.policy.mapper;

import de.hunar.insurance.customer.CustomerSummary;
import de.hunar.insurance.product.ProductSummary;
import de.hunar.insurance.policy.application.IssuePolicyCommand;
import de.hunar.insurance.policy.application.PolicyDetails;
import de.hunar.insurance.policy.domain.Policy;
import de.hunar.insurance.policy.dto.IssuePolicyRequest;
import de.hunar.insurance.shared.web.PageResponse;
import org.springframework.data.domain.Page;
import de.hunar.insurance.policy.dto.PolicyResponse;
import org.springframework.stereotype.Component;

@Component
public class PolicyMapper {
    public IssuePolicyCommand toCommand(IssuePolicyRequest request) {
        return new IssuePolicyCommand(request.customerId(), request.productId(), request.validFrom(),
                request.validTo());
    }

    public PageResponse<PolicyResponse> toPageResponse(Page<PolicyDetails> page) {
        return PageResponse.of(page, page.getContent().stream().map(this::toResponse).toList());
    }

    public PolicyResponse toResponse(PolicyDetails details) {
        Policy p = details.policy();
        CustomerSummary customer = details.customer();
        ProductSummary product = details.product();
        return new PolicyResponse(p.getId(), p.getCustomerId(), customer.customerNumber(), customer.displayName(),
                p.getProductId(), product.name(), p.getValidFrom(), p.getValidTo(), p.getCoverageLimit(),
                p.getPremium(), p.getStatus(), p.getCancelledOn(), p.getAnnualAggregateLimit(),
                p.getClaimTypes().stream().sorted().toList());
    }}
