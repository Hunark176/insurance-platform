package de.hunar.insurance.customer.application;

/** Input of the use case "create a customer", independent of the HTTP request format. */
public record CreateCustomerCommand(String customerNumber, String displayName, String email) {
}
