package de.hunar.insurance.product.domain;

import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.shared.domain.DomainException;
import de.hunar.insurance.shared.domain.GeneratedUuidV7;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Defines an insurance product and the default coverage limit and premium copied to new policies.
 */
@Entity
@Table(
        name = "products",
        // Mirrors Flyway V5; see Claim for why the indexes are declared here as well.
        indexes = @Index(name = "idx_products_active", columnList = "active")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {
    @Id
    @GeneratedUuidV7
    private UUID id;
    @NotBlank
    @Size(max = 50)
    @Column(nullable = false, unique = true, length = 50)
    private String code;
    @NotBlank
    @Size(max = 200)
    @Column(nullable = false, length = 200)
    private String name;
    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 17, fraction = 2)
    @Column(name = "coverage_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal coverageLimit;
    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 17, fraction = 2)
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal premium;
    @Column(nullable = false)
    private boolean active = true;

    /**
     * Annual aggregate as a multiple of the coverage limit ("2-fache Maximierung"): all losses of
     * one policy year together are paid up to {@code coverageLimit × factor}. {@code null} means
     * that only the per-loss coverage limit applies.
     */
    @Min(1)
    @Max(MAX_ANNUAL_AGGREGATE_FACTOR)
    @Column(name = "annual_aggregate_factor")
    private Integer annualAggregateFactor;

    /** Claim types this product covers; policies copy them at issuance. Never empty. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_claim_types", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "claim_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    @Fetch(FetchMode.SUBSELECT)
    private Set<ClaimType> claimTypes = EnumSet.noneOf(ClaimType.class);

    /** Upper bound for the annual aggregate factor; larger values are not used in practice. */
    public static final int MAX_ANNUAL_AGGREGATE_FACTOR = 10;

    /**
     * Creates an active product without an annual aggregate.
     *
     * @param code unique product code
     * @param name display name
     * @param coverageLimit positive maximum covered amount per loss
     * @param premium non-negative premium
     * @throws DomainException if text or monetary values violate product invariants
     */
    public Product(String code, String name, BigDecimal coverageLimit, BigDecimal premium) {
        this(code, name, coverageLimit, premium, null);
    }

    /**
     * Creates an active product with validated identifiers and monetary terms.
     *
     * @param code unique product code
     * @param name display name
     * @param coverageLimit positive maximum covered amount per loss
     * @param premium non-negative premium
     * @param annualAggregateFactor annual aggregate as multiple of the coverage limit, or {@code null}
     * @throws DomainException if text, monetary values or the factor violate product invariants
     */
    public Product(String code, String name, BigDecimal coverageLimit, BigDecimal premium,
                   Integer annualAggregateFactor) {
        this(code, name, coverageLimit, premium, annualAggregateFactor, EnumSet.allOf(ClaimType.class));
    }

    /**
     * Creates an active product with validated identifiers, monetary terms and covered claim types.
     *
     * @param code unique product code
     * @param name display name
     * @param coverageLimit positive maximum covered amount per loss
     * @param premium non-negative premium
     * @param annualAggregateFactor annual aggregate as multiple of the coverage limit, or {@code null}
     * @param claimTypes claim types the product covers, at least one
     * @throws DomainException if text, monetary values, the factor or the claim types violate invariants
     */
    public Product(String code, String name, BigDecimal coverageLimit, BigDecimal premium,
                   Integer annualAggregateFactor, Set<ClaimType> claimTypes) {
        if (claimTypes == null || claimTypes.isEmpty() || claimTypes.stream().anyMatch(Objects::isNull)) {
            throw new DomainException("claimTypes must contain at least one claim type");
        }
        this.claimTypes = EnumSet.copyOf(claimTypes);
        this.code = requireText(code, "code", 50);
        this.name = requireText(name, "name", 200);
        this.coverageLimit = requireAmount(coverageLimit, "coverageLimit", true);
        this.premium = requireAmount(premium, "premium", false);
        if (annualAggregateFactor != null
                && (annualAggregateFactor < 1 || annualAggregateFactor > MAX_ANNUAL_AGGREGATE_FACTOR)) {
            throw new DomainException(
                    "annualAggregateFactor must be between 1 and " + MAX_ANNUAL_AGGREGATE_FACTOR);
        }
        this.annualAggregateFactor = annualAggregateFactor;
    }

    /**
     * @param claimType claim type to check
     * @return whether this product covers claims of the given type
     */
    public boolean coversClaimType(ClaimType claimType) {
        return claimTypes.contains(claimType);
    }

    private static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.length() > maxLength) {
            throw new DomainException(field + " must be non-blank and at most " + maxLength + " characters");
        }
        return value;
    }

    private static BigDecimal requireAmount(BigDecimal value, String field, boolean mustBePositive) {
        if (value == null || (mustBePositive ? value.signum() <= 0 : value.signum() < 0)
                || value.scale() > 2 || value.precision() - value.scale() > 17) {
            throw new DomainException(field + " must fit a non-negative decimal with at most 2 decimal places");
        }
        return value;
    }
}
