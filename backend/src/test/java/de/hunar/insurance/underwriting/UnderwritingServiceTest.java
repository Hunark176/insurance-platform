package de.hunar.insurance.underwriting;

import de.hunar.insurance.customer.CustomerApi;
import de.hunar.insurance.customer.CustomerSummary;
import de.hunar.insurance.product.ProductApi;
import de.hunar.insurance.product.ProductSummary;
import de.hunar.insurance.underwriting.application.UnderwritingService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static de.hunar.insurance.support.TestIds.id;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UnderwritingServiceTest {
    private final CustomerApi customers = mock(CustomerApi.class);
    private final ProductApi products = mock(ProductApi.class);
    private final UnderwritingService service = new UnderwritingService(customers, products);

    @Test
    void anActiveCustomerMayGetAnActiveProduct() {
        givenCustomer(true);
        givenProduct(true);

        assertThat(service.canIssue(id(1), id(2))).isTrue();
    }

    @Test
    void anInactiveCustomerGetsNoNewPolicy() {
        givenCustomer(false);
        givenProduct(true);

        assertThat(service.check(id(1), id(2)).eligible()).isFalse();
    }

    @Test
    void anInactiveProductIsNotIssued() {
        givenCustomer(true);
        givenProduct(false);

        assertThat(service.canIssue(id(1), id(2))).isFalse();
    }

    @Test
    void anUnknownCustomerIsNotEligible() {
        assertThat(service.canIssue(id(1), id(2))).isFalse();
    }

    private void givenCustomer(boolean active) {
        when(customers.exists(id(1))).thenReturn(true);
        when(customers.findById(id(1))).thenReturn(new CustomerSummary(id(1), "C-1", "Test Customer", active));
    }

    private void givenProduct(boolean active) {
        when(products.findById(id(2))).thenReturn(
                new ProductSummary(id(2), "P-2", "Test Product", BigDecimal.TEN, BigDecimal.ONE, active, null));
    }
}
