package de.hunar.insurance.underwriting.application;

import de.hunar.insurance.customer.CustomerApi;
import de.hunar.insurance.product.ProductApi;
import de.hunar.insurance.underwriting.UnderwritingApi;
import de.hunar.insurance.underwriting.domain.UnderwritingDecision;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.UUID;

/**
 * Evaluates policy-issuance eligibility using customer and product module contracts.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UnderwritingService implements UnderwritingApi {
    private final CustomerApi customerApi;
    private final ProductApi productApi;

    /**
     * Applies the current underwriting rule: the customer must exist and the product must be active.
     *
     * @param customerId customer to evaluate
     * @param productId product to evaluate
     * @return whether a policy can be issued for the supplied combination
     */
    @Override
    public boolean canIssue(UUID customerId, UUID productId) {
        boolean customerExists = customerApi.exists(customerId);
        boolean productActive = customerExists && productApi.findById(productId).active();
        boolean eligible = customerExists && productActive;
        log.debug("Policy issuance eligibility evaluated: customerId={} productId={} customerExists={} productActive={}",
                customerId, productId, customerExists, productActive);
        return eligible;
    }

    /**
     * Evaluates eligibility and returns an explanatory decision.
     *
     * @param customerId customer to evaluate
     * @param productId product to evaluate
     * @return eligibility result with a human-readable reason
     */
    public UnderwritingDecision check(UUID customerId, UUID productId) {
        boolean eligible = canIssue(customerId, productId);
        log.info("Underwriting check completed: customerId={} productId={} eligible={}",
                customerId, productId, eligible);
        return new UnderwritingDecision(customerId, productId, eligible,
                eligible ? "Eligible for issue" : "Customer or product is not eligible");
    }
}
