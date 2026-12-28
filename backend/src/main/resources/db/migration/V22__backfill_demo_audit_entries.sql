-- The demo data is inserted with SQL and therefore bypasses the application, which writes the
-- audit trail. Without entries every history of a demo record is empty. This adds the entries the
-- application would have written, as actor SYSTEM without a request id. Records that already have
-- an entry for an action keep theirs. db/demo-data.sql contains the same statement.
with policy_times as (
    select id, status, cancelled_on,
           least(valid_from + time '09:00', localtimestamp)::timestamp with time zone as issued_at
    from policies
),
history (occurred_at, action, entity_type, entity_id, summary) as (
    select coalesce(min(t.issued_at), current_timestamp) - interval '1 day',
           'CREATED', 'CUSTOMER', c.id, 'customer created'
    from customers c
    left join policies p on p.customer_id = c.id
    left join policy_times t on t.id = p.id
    group by c.id
    union all
    select coalesce((select min(issued_at) from policy_times), current_timestamp) - interval '30 days',
           'CREATED', 'PRODUCT', id, 'product created'
    from products
    union all
    select issued_at, 'CREATED', 'POLICY', id, 'status=ACTIVE'
    from policy_times
    union all
    select greatest(least(cancelled_on + time '10:00', localtimestamp)::timestamp with time zone, issued_at),
           'STATUS_CHANGED', 'POLICY', id, 'from=ACTIVE,to=CANCELLED,effectiveOn=' || cancelled_on
    from policy_times
    where status = 'CANCELLED'
    union all
    select t.issued_at + interval '1 second', 'CREATED', 'INVOICE', i.id, 'policyId=' || i.policy_id
    from invoices i
    join policy_times t on t.id = i.policy_id
    union all
    select created_at, 'CREATED', 'CLAIM', id, 'status=RECEIVED'
    from claims
    union all
    select case when status = 'IN_REVIEW' then updated_at
                else created_at + (updated_at - created_at) / 2 end,
           'STATUS_CHANGED', 'CLAIM', id, 'from=RECEIVED,to=IN_REVIEW'
    from claims
    where status <> 'RECEIVED'
    union all
    select updated_at, 'STATUS_CHANGED', 'CLAIM', id, 'from=IN_REVIEW,to=' || status
    from claims
    where status in ('APPROVED', 'REJECTED')
    union all
    select cl.updated_at + interval '1 second', 'CREATED', 'PAYOUT', p.id,
           'claimId=' || p.claim_id || ',policyId=' || p.policy_id
    from payouts p
    join claims cl on cl.id = p.claim_id
    union all
    select least(cl.updated_at + interval '1 hour', current_timestamp),
           'STATUS_CHANGED', 'PAYOUT', p.id, 'from=CREATED,to=EXECUTED'
    from payouts p
    join claims cl on cl.id = p.claim_id
    where p.status = 'EXECUTED'
    union all
    select created_at, 'CREATED', 'CREDIT_NOTE', id,
           'policyId=' || policy_id || ',days=' || credited_days || '/' || term_days
    from credit_notes
)
insert into audit_entries (occurred_at, actor, action, entity_type, entity_id, summary)
select h.occurred_at, 'SYSTEM', h.action, h.entity_type, h.entity_id::text, h.summary
from history h
where not exists (select 1 from audit_entries a
                  where a.entity_type = h.entity_type
                    and a.entity_id = h.entity_id::text
                    and a.action = h.action);
