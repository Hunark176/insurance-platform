-- Replace all numeric identifiers with UUIDs, keeping every row and relationship.
--
-- Existing ids are converted deterministically: number n becomes
-- 00000000-0000-7000-8000-<n as 12 hex digits>. The same rule can therefore be applied to
-- references stored as text (audit trail, event outbox), old rows keep their order, and they
-- sort before every id created from now on.
--
-- New ids are UUIDv7 (time-ordered). The application assigns them itself; the database default
-- serves plain SQL inserts such as the demo data.

create function uuid_v7() returns uuid
    language sql
    volatile
as
$$
select (lpad(to_hex(div(t.us, 1000)::bigint), 12, '0')
    || '7'
    || lpad(to_hex(div(mod(t.us, 1000) * 4096, 1000)::integer), 3, '0')
    || substr(replace(gen_random_uuid()::text, '-', ''), 17, 16))::uuid
from (select floor(extract(epoch from clock_timestamp()) * 1000000) as us) t
$$;

-- Helpers used only by this migration (dropped at the end).
create function v19_uuid(old_id bigint) returns uuid
    language sql
    immutable
as
$$ select ('00000000-0000-7000-8000-' || lpad(to_hex(old_id), 12, '0'))::uuid $$;

-- Rewrites numeric ids inside stored events. Only the value changes, the formatting stays, so
-- the text still equals what the application serializes when it marks a publication completed.
create function v19_event(payload text) returns text
    language plpgsql
as
$$
declare
    found text[];
begin
    loop
        found := regexp_match(payload, '"(claimId|policyId|customerId)":([0-9]+)');
        exit when found is null;
        payload := regexp_replace(payload,
            '"' || found[1] || '":' || found[2] || '(?![0-9])',
            '"' || found[1] || '":"' || v19_uuid(found[2]::bigint) || '"');
    end loop;
    return payload;
end
$$;

create function v19_summary(summary text) returns text
    language plpgsql
as
$$
declare
    found text[];
begin
    loop
        found := regexp_match(summary, '(claimId|policyId|customerId)=([0-9]+)(?![0-9a-f-])');
        exit when found is null;
        summary := regexp_replace(summary,
            found[1] || '=' || found[2] || '(?![0-9a-f-])',
            found[1] || '=' || v19_uuid(found[2]::bigint));
    end loop;
    return summary;
end
$$;

-- Foreign keys block type changes. Remember their definitions (names differ between databases
-- that were created at different times), drop them and recreate them afterwards.
create temporary table v19_foreign_keys on commit drop as
select conrelid::regclass::text as table_name,
       conname::text            as constraint_name,
       pg_get_constraintdef(oid) as definition
from pg_constraint
where contype = 'f'
  and confrelid in ('customers'::regclass, 'products'::regclass, 'policies'::regclass, 'claims'::regclass);

do
$$
declare
    fk record;
begin
    for fk in select * from v19_foreign_keys
        loop
            execute format('alter table %s drop constraint %I', fk.table_name, fk.constraint_name);
        end loop;
end
$$;

-- Primary keys: remove the number generator, convert, set the new default.
do
$$
declare
    target text;
begin
    foreach target in array array ['customers', 'products', 'policies', 'claims', 'payouts', 'invoices',
        'credit_notes', 'audit_entries', 'idempotency_records']
        loop
            -- Cached responses contain the old ids; they only live for 24 hours anyway.
            if target = 'idempotency_records' then
                delete from idempotency_records;
            end if;
            execute format('alter table %I alter column id drop identity if exists', target);
            execute format('alter table %I alter column id drop default', target);
            execute format('alter table %I alter column id type uuid using v19_uuid(id)', target);
            execute format('alter table %I alter column id set default uuid_v7()', target);
        end loop;
end
$$;

drop sequence if exists audit_entries_id_seq;

-- References between the tables.
alter table policies
    alter column customer_id type uuid using v19_uuid(customer_id),
    alter column product_id type uuid using v19_uuid(product_id);
alter table claims
    alter column policy_id type uuid using v19_uuid(policy_id);
alter table payouts
    alter column claim_id type uuid using v19_uuid(claim_id),
    alter column policy_id type uuid using v19_uuid(policy_id);
alter table invoices
    alter column policy_id type uuid using v19_uuid(policy_id),
    alter column customer_id type uuid using v19_uuid(customer_id);
alter table credit_notes
    alter column policy_id type uuid using v19_uuid(policy_id),
    alter column customer_id type uuid using v19_uuid(customer_id);

do
$$
declare
    fk record;
begin
    for fk in select * from v19_foreign_keys
        loop
            execute format('alter table %s add constraint %I %s', fk.table_name, fk.constraint_name, fk.definition);
        end loop;
end
$$;

-- References stored as text.
update audit_entries
set entity_id = v19_uuid(entity_id::bigint)::text
where entity_type in ('CUSTOMER', 'PRODUCT', 'POLICY', 'CLAIM', 'PAYOUT', 'INVOICE', 'CREDIT_NOTE')
  and entity_id ~ '^[0-9]+$';

update audit_entries
set summary = v19_summary(summary)
where summary ~ '(claimId|policyId|customerId)=[0-9]';

update event_publication set serialized_event = v19_event(serialized_event);
update event_publication_archive set serialized_event = v19_event(serialized_event);

drop function v19_event(text);
drop function v19_summary(text);
drop function v19_uuid(bigint);
