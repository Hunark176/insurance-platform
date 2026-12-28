/**
 * Read-only view across modules: everything the audit trail knows about one customer. It is a
 * module of its own because the audit module must not depend on the modules that write to it.
 */
@org.springframework.modulith.ApplicationModule(allowedDependencies = {
        "audit", "billing", "claim", "customer", "policy", "shared::web"
})
package de.hunar.insurance.customerhistory;
