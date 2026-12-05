package de.hunar.insurance.customer;

import de.hunar.insurance.customer.mapper.CustomerMapper;
import org.junit.jupiter.api.Test;

import static de.hunar.insurance.support.TestIds.id;
import static org.assertj.core.api.Assertions.assertThat;

class CustomerPublicResponseTest {

    @Test
    void reportsAnInactiveCustomerAsInactiveAndHidesTheEmail() {
        var response = new CustomerMapper()
                .toPublicResponse(new CustomerSummary(id(1), "C-1", "Test Customer", false));

        assertThat(response.active()).isFalse();
        assertThat(response.email()).isNull();
    }
}
