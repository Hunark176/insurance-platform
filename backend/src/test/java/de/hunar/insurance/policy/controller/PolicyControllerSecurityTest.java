package de.hunar.insurance.policy.controller;

import static de.hunar.insurance.support.TestIds.id;
import de.hunar.insurance.policy.application.PolicyService;
import de.hunar.insurance.customer.CustomerSummary;
import de.hunar.insurance.policy.application.PolicyDetails;
import de.hunar.insurance.policy.domain.Policy;
import de.hunar.insurance.policy.mapper.PolicyMapper;
import de.hunar.insurance.product.ProductSummary;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import de.hunar.insurance.shared.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PolicyController.class)
@Import({SecurityConfig.class, PolicyMapper.class})
class PolicyControllerSecurityTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PolicyService policyService;

    @Test
    void anonymousRequestsMayReadPolicies() throws Exception {
        when(policyService.findPage(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/policies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @WithMockUser(username = "clerk", roles = "CLERK")
    void authenticatedUserMayReadAllPolicies() throws Exception {
        Policy policy = new Policy(id(2), id(3), LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1),
                BigDecimal.TEN, BigDecimal.ONE);
        ReflectionTestUtils.setField(policy, "id", id(1));
        PolicyDetails details = new PolicyDetails(policy, new CustomerSummary(id(2), "C-2", "Test Customer", true),
                new ProductSummary(id(3), "P-3", "Test Product", BigDecimal.TEN, BigDecimal.ONE, true, null));
        when(policyService.findPage(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(details), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/policies").param("page", "0").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id(1).toString()))
                .andExpect(jsonPath("$.content[0].customerId").value(id(2).toString()))
                .andExpect(jsonPath("$.content[0].customerName").value("Test Customer"))
                .andExpect(jsonPath("$.content[0].productId").value(id(3).toString()))
                .andExpect(jsonPath("$.content[0].productName").value("Test Product"));
    }
}
