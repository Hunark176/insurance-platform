package de.hunar.insurance.billing.domain;

import de.hunar.insurance.shared.domain.GeneratedUuidV7;
import de.hunar.insurance.shared.domain.DomainException;
import de.hunar.insurance.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "payouts",
        // Mirrors Flyway V6; see Claim for why the indexes are declared here as well.
        indexes = {
                @Index(name = "idx_payouts_policy_id", columnList = "policy_id"),
                @Index(name = "idx_payouts_status", columnList = "status")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payout {
    @Id
    @GeneratedUuidV7
    private UUID id;

    @NotNull
    @Column(name = "claim_id", nullable = false, unique = true)
    private UUID claimId;

    @NotNull
    @Column(name = "policy_id", nullable = false)
    private UUID policyId;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 17, fraction = 2)
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @NotBlank
    @Size(min = 3, max = 3)
    @Column(nullable = false, length = 3)
    private String currency;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayoutStatus status;

    @Version
    @Column(nullable = false)
    private long version;

    private Payout(UUID claimId, UUID policyId, Money amount) {
        this.claimId = Objects.requireNonNull(claimId, "claimId must not be null");
        this.policyId = Objects.requireNonNull(policyId, "policyId must not be null");
        Money requiredAmount = Objects.requireNonNull(amount, "amount must not be null");
        if (requiredAmount.amount().signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero");
        }
        this.amount = requiredAmount.amount();
        this.currency = requiredAmount.currency().getCurrencyCode();
        this.status = PayoutStatus.CREATED;
    }

    public static Payout create(UUID claimId, UUID policyId, Money amount) {
        return new Payout(claimId, policyId, amount);
    }

    public void markPaid() {
        if (status != PayoutStatus.CREATED) {
            throw new DomainException("Only a newly created payout can be paid");
        }
        status = PayoutStatus.EXECUTED;
    }
}
