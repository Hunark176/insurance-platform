-- H2 only (dev profile and tests): Hibernate creates the schema there, so the database default
-- that Flyway V19 defines on PostgreSQL is added here. dev-data.sql inserts rows without ids.
create alias if not exists uuid_v7 for 'de.hunar.insurance.shared.domain.UuidV7.next';
alter table customers alter column id set default uuid_v7();
alter table products alter column id set default uuid_v7();
alter table policies alter column id set default uuid_v7();
alter table claims alter column id set default uuid_v7();
alter table invoices alter column id set default uuid_v7();
alter table payouts alter column id set default uuid_v7();

-- Hibernate maps the serialized event to varchar(255), which is too short for events with UUIDs.
-- PostgreSQL uses "text" (Flyway V13).
alter table event_publication alter column serialized_event varchar(4000);
