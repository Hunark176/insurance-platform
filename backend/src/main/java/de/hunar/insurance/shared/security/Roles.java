package de.hunar.insurance.shared.security;

/**
 * Business roles of the application.
 *
 * <p>{@code @PreAuthorize} expressions are strings and use the constant names.</p>
 */
public enum Roles {
    CUSTOMER,
    CLERK,
    ADMIN;

    /** Name of the Spring Security authority granted for this role. */
    public String authority() {
        return "ROLE_" + name();
    }
}
