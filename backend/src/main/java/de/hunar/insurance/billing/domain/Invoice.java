package de.hunar.insurance.billing.domain;

import de.hunar.insurance.shared.domain.GeneratedUuidV7;
import de.hunar.insurance.shared.domain.Money;
import jakarta.persistence.*;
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
@Table(name = "invoices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invoice {
    @Id
    @GeneratedUuidV7
    private UUID id;
    @NotNull
    @Column(nullable = false, unique = true)
    private UUID policyId;
    @NotNull
    @Column(nullable = false)
    private UUID customerId;
    @NotNull
    @DecimalMin("0.00")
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
    private InvoiceStatus status;

    private Invoice(UUID policyId, UUID customerId, Money premium) {
        this.policyId = Objects.requireNonNull(policyId, "policyId must not be null");
        this.customerId = Objects.requireNonNull(customerId, "customerId must not be null");
        Money requiredPremium = Objects.requireNonNull(premium, "premium must not be null");
        this.amount = requiredPremium.amount();
        this.currency = requiredPremium.currency().getCurrencyCode();
        this.status = InvoiceStatus.OPEN;
    }

    public static Invoice create(UUID policyId, UUID customerId, Money premium) {
        return new Invoice(policyId, customerId, premium);
    }
}
