-- Empties all business data before the demo data is loaded again.
--
-- Used only by ops/reset-demo-data.sh, which runs this file together with
-- backend/src/main/resources/db/demo-data.sql in ONE transaction
-- (psql --single-transaction): if loading the demo data fails, the TRUNCATE is
-- rolled back as well and the existing data stays untouched.
--
-- Schema and Flyway history are not touched. The reloaded demo data gets new
-- ids (UUIDv7, assigned by the database default).

truncate table
    claims,
    payouts,
    invoices,
    credit_notes,
    policies,
    customers,
    products,
    product_claim_types,
    policy_claim_types,
    audit_entries,
    event_publication,
    event_publication_archive,
    idempotency_records
cascade;
