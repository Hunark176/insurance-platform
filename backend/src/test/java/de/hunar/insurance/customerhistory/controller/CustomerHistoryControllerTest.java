package de.hunar.insurance.customerhistory.controller;

import de.hunar.insurance.customerhistory.application.CustomerHistoryService;
import de.hunar.insurance.shared.security.SecurityConfig;
import de.hunar.insurance.shared.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerHistoryController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class CustomerHistoryControllerTest {
    private static final String URL = "/api/audit-trail/customers/00000000-0000-7000-8000-000000000001";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerHistoryService service;

    @Test
    void anonymousCallersMayNotReadACustomerHistory() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "clerk", roles = "CLERK")
    void clerksMayNotReadACustomerHistory() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }
}
