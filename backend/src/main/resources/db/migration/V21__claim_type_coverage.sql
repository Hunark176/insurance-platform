-- Claim types covered by a product ("Schadenarten").
--
-- A product states which claim types it covers; a claim of another type is rejected
-- at reporting and at approval. Like the coverage limit, the claim types are copied to
-- each policy at issuance, so later product changes do not alter existing contracts.

create table product_claim_types (
    product_id uuid        not null references products (id),
    claim_type varchar(20) not null,
    primary key (product_id, claim_type),
    constraint ck_product_claim_types_type
        check (claim_type in ('AUTO', 'HOME', 'LIFE', 'LIABILITY'))
);

create table policy_claim_types (
    policy_id  uuid        not null references policies (id),
    claim_type varchar(20) not null,
    primary key (policy_id, claim_type),
    constraint ck_policy_claim_types_type
        check (claim_type in ('AUTO', 'HOME', 'LIFE', 'LIABILITY'))
);

-- Known demo products cover exactly their own line of business.
insert into product_claim_types (product_id, claim_type)
select p.id, t.claim_type
from products p
join (values
    ('AUTO-KOMFORT', 'AUTO'),
    ('HAUSRAT-PLUS', 'HOME'),
    ('PRIVAT-HAFTPFLICHT', 'LIABILITY'),
    ('RISIKO-LEBEN', 'LIFE'),
    ('DEMO-COMPREHENSIVE', 'AUTO'),
    ('DEMO-COMPREHENSIVE', 'HOME'),
    ('DEMO-COMPREHENSIVE', 'LIABILITY')
) as t (code, claim_type) on t.code = p.code;

-- Every other product keeps today's behaviour: it covers all claim types, so no
-- existing policy or claim becomes unusable.
insert into product_claim_types (product_id, claim_type)
select p.id, t.claim_type
from products p
cross join (values ('AUTO'), ('HOME'), ('LIFE'), ('LIABILITY')) as t (claim_type)
where not exists (select 1 from product_claim_types existing where existing.product_id = p.id);

-- Existing policies take over the claim types of their product.
insert into policy_claim_types (policy_id, claim_type)
select po.id, pct.claim_type
from policies po
join product_claim_types pct on pct.product_id = po.product_id;
