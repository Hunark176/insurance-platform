package de.hunar.insurance.policy;

import de.hunar.insurance.shared.domain.DomainException;
import de.hunar.insurance.policy.domain.CoveragePeriod;
import de.hunar.insurance.policy.domain.Policy;
import de.hunar.insurance.policy.domain.PolicyStatus;
import de.hunar.insurance.policy.domain.ProductTerms;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static de.hunar.insurance.support.TestIds.id;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PolicyIssueTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final CoveragePeriod TERM = new CoveragePeriod(START, START.plusYears(1));

    @Test
    void copiesTheProductTermsAndDerivesTheAnnualAggregate() {
        Policy policy = Policy.issue(id(1), id(2), TERM,
                new ProductTerms(new BigDecimal("1000.00"), new BigDecimal("50.00"), 2));

        assertThat(policy.getStatus()).isEqualTo(PolicyStatus.ACTIVE);
        assertThat(policy.getValidFrom()).isEqualTo(START);
        assertThat(policy.getCoverageLimit()).isEqualByComparingTo("1000.00");
        assertThat(policy.getPremium()).isEqualByComparingTo("50.00");
        assertThat(policy.getAnnualAggregateLimit()).isEqualByComparingTo("2000.00");
    }

    @Test
    void hasNoAnnualAggregateWithoutAFactor() {
        Policy policy = Policy.issue(id(1), id(2), TERM,
                new ProductTerms(BigDecimal.TEN, BigDecimal.ONE, null));

        assertThat(policy.getAnnualAggregateLimit()).isNull();
    }

    @Test
    void aCoveragePeriodMustEndAfterItStarts() {
        assertThatThrownBy(() -> new CoveragePeriod(START, START))
                .isInstanceOf(DomainException.class)
                .hasMessage("validTo must be after validFrom");
    }
}
