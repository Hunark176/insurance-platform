package de.hunar.insurance.shared.security;

import de.hunar.insurance.billing.domain.Payout;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import static de.hunar.insurance.support.TestIds.id;
import de.hunar.insurance.billing.application.BillingService;
import de.hunar.insurance.billing.controller.BillingController;
import de.hunar.insurance.claim.application.ClaimDetails;
import de.hunar.insurance.claim.application.ClaimService;
import de.hunar.insurance.claim.controller.ClaimController;
import de.hunar.insurance.claim.domain.Claim;
import de.hunar.insurance.claim.domain.ClaimStatus;
import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.claim.mapper.ClaimMapper;
import de.hunar.insurance.billing.mapper.PayoutMapper;
import de.hunar.insurance.policy.PolicySnapshot;
import de.hunar.insurance.shared.domain.Money;
import de.hunar.insurance.shared.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the role model with the configured demo accounts and real HTTP Basic credentials.
 */
@WebMvcTest({ClaimController.class, BillingController.class, AuthController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class, ClaimMapper.class, PayoutMapper.class})
class ApiAuthorizationTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private ClaimService claimService;
    @MockitoBean
    private BillingService billingService;

    @Test
    void anonymousStatusChangeIsRejectedWithUnauthorized() throws Exception {
        mockMvc.perform(patch("/api/claims/00000000-0000-7000-8000-000000000001/status").param("newStatus", "APPROVED"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"Insurance Platform\""))
                // Same ProblemDetail format as every other API error.
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Authentication is required"))
                .andExpect(jsonPath("$.instance").value("/api/claims/00000000-0000-7000-8000-000000000001/status"));

        verifyNoInteractions(claimService);
    }

    @Test
    void deniedDeleteIsReportedAsProblemDetail() throws Exception {
        mockMvc.perform(delete("/api/claims/00000000-0000-7000-8000-000000000001").with(httpBasic("admin", "admin")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value("Access is denied"));
    }

    @Test
    void ajaxRequestsDoNotTriggerTheBrowserLoginDialog() throws Exception {
        mockMvc.perform(patch("/api/claims/00000000-0000-7000-8000-000000000001/status").param("newStatus", "APPROVED")
                        .header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mockMvc.perform(patch("/api/claims/00000000-0000-7000-8000-000000000001/status").param("newStatus", "APPROVED")
                        .with(httpBasic("clerk", "wrong")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(claimService);
    }

    @Test
    void customerMayNotChangeClaimStatus() throws Exception {
        mockMvc.perform(patch("/api/claims/00000000-0000-7000-8000-000000000001/status").param("newStatus", "APPROVED")
                        .with(httpBasic("customer", "customer")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(claimService);
    }

    @Test
    void clerkMayChangeClaimStatus() throws Exception {
        when(claimService.changeStatus(id(1), ClaimStatus.IN_REVIEW)).thenReturn(claimDetails());

        mockMvc.perform(patch("/api/claims/00000000-0000-7000-8000-000000000001/status").param("newStatus", "IN_REVIEW")
                        .with(httpBasic("clerk", "clerk")))
                .andExpect(status().isOk());

        verify(claimService).changeStatus(id(1), ClaimStatus.IN_REVIEW);
    }

    @Test
    void customerMayReportClaim() throws Exception {
        String body = """
                {"policyId": "00000000-0000-7000-8000-000000000001", "occurredOn": "%s", "customerNumber": "K-1",
                 "claimType": "AUTO", "amount": 100.00}
                """.formatted(LocalDate.now().minusDays(1));
        when(claimService.createClaim(any())).thenReturn(claimDetails());

        mockMvc.perform(post("/api/claims").contentType(MediaType.APPLICATION_JSON).content(body)
                        .with(httpBasic("customer", "customer")))
                .andExpect(status().isCreated());

        verify(claimService).createClaim(any());
    }

    private static ClaimDetails claimDetails() {
        LocalDate lossDate = LocalDate.now().minusDays(1);
        Claim claim = Claim.create(id(1), lossDate, ClaimType.AUTO, null, new BigDecimal("100.00"));
        PolicySnapshot policy = new PolicySnapshot(id(1), id(2), "K-1", "Test Customer", id(3),
                lossDate.minusMonths(1), lossDate.plusMonths(1), Money.eur(new BigDecimal("1000.00")), null,
                java.util.EnumSet.allOf(ClaimType.class));
        return new ClaimDetails(claim, policy);
    }

    @Test
    void anonymousCannotReportClaim() throws Exception {
        mockMvc.perform(post("/api/claims").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(claimService);
    }

    @Test
    void onlyAdminMayExecutePayouts() throws Exception {
        mockMvc.perform(post("/api/payouts/00000000-0000-7000-8000-000000000001/pay").with(httpBasic("clerk", "clerk")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(billingService);

        when(billingService.markPaid(id(1)))
                .thenReturn(Payout.create(id(2), id(3), Money.eur(new BigDecimal("10.00"))));
        mockMvc.perform(post("/api/payouts/00000000-0000-7000-8000-000000000001/pay").with(httpBasic("admin", "admin")))
                .andExpect(status().isOk());
        verify(billingService).markPaid(id(1));
    }

    @Test
    void payoutsRemainPubliclyReadable() throws Exception {
        when(billingService.findPayouts(any())).thenReturn(Page.empty(PageRequest.of(0, 20)));

        mockMvc.perform(get("/api/payouts"))
                .andExpect(status().isOk());
    }

    @Test
    void meReturnsTheAuthenticatedUserAndRoles() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(httpBasic("clerk", "clerk")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("clerk"))
                .andExpect(jsonPath("$.roles[0]").value("CLERK"));
    }

    @Test
    void meNamesTheCustomerOfACustomerLogin() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(httpBasic("customer", "customer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerNumber").value("DEMO-1001"));
        mockMvc.perform(get("/api/auth/me").with(httpBasic("clerk", "clerk")))
                .andExpect(jsonPath("$.customerNumber").doesNotExist());
    }

    @Test
    void listsRejectInvalidPagination() throws Exception {
        mockMvc.perform(get("/api/payouts").param("size", "101")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/payouts").param("page", "-1")).andExpect(status().isBadRequest());
        verifyNoInteractions(billingService);
    }

    @Test
    void meRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void demoAccountsArePublishedForAnonymousVisitors() throws Exception {
        mockMvc.perform(get("/api/auth/demo-accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[?(@.username == 'clerk')].role").value("CLERK"));
    }
}
