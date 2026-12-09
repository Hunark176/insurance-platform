package de.hunar.insurance.shared.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The limiter runs in the real filter chain before Spring Security, so failed logins count too.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "insurance.events.maintenance.enabled=false",
        "insurance.rate-limit.enabled=true",
        "insurance.rate-limit.writes-per-minute=2"
})
@Import(RateLimitIntegrationTest.FixedClockConfiguration.class)
class RateLimitIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void failedLoginAttemptsAreLimitedBeforeAuthentication() throws Exception {
        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(patch("/api/claims/1/status").param("newStatus", "IN_REVIEW")
                            .with(httpBasic("clerk", "wrong-password")))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(patch("/api/claims/1/status").param("newStatus", "IN_REVIEW")
                        .with(httpBasic("clerk", "wrong-password")))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    /**
     * The limiter counts per calendar minute of the clock. A fixed clock keeps the three requests in
     * one window; with the system clock they could straddle a minute boundary and not reach the limit.
     */
    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-11-01T12:00:30Z"), ZoneOffset.UTC);
        }
    }
}
