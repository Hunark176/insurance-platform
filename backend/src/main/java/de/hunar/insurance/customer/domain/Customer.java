package de.hunar.insurance.customer.domain;

import de.hunar.insurance.shared.domain.DomainException;
import de.hunar.insurance.shared.domain.GeneratedUuidV7;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import java.util.UUID;

/**
 * Stores the customer identity and contact details used by the insurance modules.
 *
 * <p>Customer number and email are unique at the persistence layer.</p>
 */
@Entity
@Table(
        name = "customers",
        // Mirrors Flyway V4; see Claim for why the indexes are declared here as well.
        indexes = @Index(name = "idx_customers_active", columnList = "active")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Customer {
    @Id
    @GeneratedUuidV7
    private UUID id;
    @NotBlank
    @Size(max = 50)
    @Column(name = "customer_number", nullable = false, unique = true, length = 50)
    private String customerNumber;
    @NotBlank
    @Size(max = 200)
    @Column(name = "display_name", nullable = false, length = 200)
    private String displayName;
    @NotBlank
    @Email
    @Size(max = 320)
    @Column(nullable = false, unique = true, length = 320)
    private String email;
    @Column(nullable = false)
    private boolean active = true;

    /**
     * Creates an active customer after checking required text values and their maximum lengths.
     *
     * @param customerNumber unique customer reference
     * @param displayName customer name shown to users
     * @param email customer email address
     * @throws DomainException if a value is blank or exceeds its allowed length
     */
    public Customer(String customerNumber, String displayName, String email) {
        this.customerNumber = requireText(customerNumber, "customerNumber", 50);
        this.displayName = requireText(displayName, "displayName", 200);
        this.email = requireText(email, "email", 320);
    }

    private static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.length() > maxLength) {
            throw new DomainException(field + " must be non-blank and at most " + maxLength + " characters");
        }
        return value;
    }
}
