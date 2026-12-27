package de.hunar.insurance.claim.controller;

import static de.hunar.insurance.support.TestIds.id;
import de.hunar.insurance.claim.application.ClaimService;
import de.hunar.insurance.claim.mapper.ClaimMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@WebMvcTest(ClaimController.class)
@Import({de.hunar.insurance.shared.security.SecurityConfig.class, ClaimMapper.class})
class ClaimControllerSecurityTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private ClaimService claimService;

    @Test
    void anonymousRequestsMayReadClaims() throws Exception {
        when(claimService.getClaims(any(Pageable.class), isNull()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/claims"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deletionIsDisabledEvenForAdministrators() throws Exception {
        mockMvc.perform(delete("/api/claims/00000000-0000-7000-8000-000000000001"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(claimService);
    }

    @Test
    @WithMockUser(username = "clerk", roles = "CLERK")
    void authenticatedClerkMayReadClaims() throws Exception {
        when(claimService.getClaims(any(Pageable.class), isNull()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/claims"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    @WithMockUser(username = "clerk", roles = "CLERK")
    void policyFilterAndPageParametersAreForwarded() throws Exception {
        when(claimService.getClaims(any(Pageable.class), eq(id(12345))))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(1, 5), 0));

        mockMvc.perform(get("/api/claims").param("page", "1").param("size", "5").param("policyId", id(12345).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5));

        verify(claimService).getClaims(argThat(pageable ->
                pageable.getPageNumber() == 1
                        && pageable.getPageSize() == 5
                        && pageable.getSort().getOrderFor("createdAt").isDescending()
                        && pageable.getSort().getOrderFor("id").isDescending()), eq(id(12345)));
    }

    @Test
    @WithMockUser(username = "clerk", roles = "CLERK")
    void invalidPaginationParametersAreRejected() throws Exception {
        mockMvc.perform(get("/api/claims").param("page", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/claims").param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/claims").param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/claims").param("policyId", "not-a-uuid"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(claimService);
    }

    @Test
    @WithMockUser(username = "clerk", roles = "CLERK")
    void amountsWithMoreThanTwoDecimalPlacesAreRejected() throws Exception {
        mockMvc.perform(post("/api/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "policyId": "%s",
                                  "occurredOn": "2026-10-03",
                                  "customerNumber": "DEMO-1001",
                                  "claimType": "AUTO",
                                  "amount": 100.555
                                }
                                """.formatted(id(1))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(claimService);
    }
}
