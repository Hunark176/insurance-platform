package de.hunar.insurance.policy.controller;

import static de.hunar.insurance.support.TestIds.id;
import de.hunar.insurance.policy.application.PolicyService;
import de.hunar.insurance.policy.dto.PolicyResponse;
import de.hunar.insurance.shared.web.PageResponse;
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
@Import(SecurityConfig.class)
class PolicyControllerSecurityTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PolicyService policyService;

    @Test
    void anonymousRequestsMayReadPolicies() throws Exception {
        when(policyService.findPage(any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));

        mockMvc.perform(get("/api/policies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @WithMockUser(username = "clerk", roles = "CLERK")
    void authenticatedUserMayReadAllPolicies() throws Exception {
        when(policyService.findPage(any(Pageable.class))).thenReturn(new PageResponse<>(List.of(
                new PolicyResponse(id(1), id(2), "C-2", "Test Customer", id(3), "Test Product",
                        null, null, null, null, null, null, null)), 0, 20, 1, 1, true, true));

        mockMvc.perform(get("/api/policies").param("page", "0").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id(1).toString()))
                .andExpect(jsonPath("$.content[0].customerId").value(id(2).toString()))
                .andExpect(jsonPath("$.content[0].customerName").value("Test Customer"))
                .andExpect(jsonPath("$.content[0].productId").value(id(3).toString()))
                .andExpect(jsonPath("$.content[0].productName").value("Test Product"));
    }
}
