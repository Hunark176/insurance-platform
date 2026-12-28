-- Demo data: loaded by ops/reset-demo-data.sh on the production database and by
-- InsurancePlatformApplicationTests, which counts on exactly this data (the schema itself comes from
-- Flyway; V10 seeds the same data on a new database). Runs on PostgreSQL, the only database.
-- Synthetic development data only. All email addresses use the reserved .test domain.
insert into customers (customer_number, display_name, email, active) values
    ('DEMO-1001', 'Anna Schneider', 'anna.schneider.1001@example.test', true),
    ('DEMO-1002', 'Jonas Weber', 'jonas.weber.1002@example.test', true),
    ('DEMO-1003', 'Lena Fischer', 'lena.fischer.1003@example.test', true),
    ('DEMO-1004', 'Matteo Wagner', 'matteo.wagner.1004@example.test', true),
    ('DEMO-1005', 'Emilia Becker', 'emilia.becker.1005@example.test', true),
    ('DEMO-1006', 'Leon Hoffmann', 'leon.hoffmann.1006@example.test', true),
    ('DEMO-1007', 'Mia Schulz', 'mia.schulz.1007@example.test', true),
    ('DEMO-1008', 'Elias Koch', 'elias.koch.1008@example.test', true),
    ('DEMO-1009', 'Clara Richter', 'clara.richter.1009@example.test', true),
    ('DEMO-1010', 'Ben Wolf', 'ben.wolf.1010@example.test', true),
    ('DEMO-1011', 'Sophia Neumann', 'sophia.neumann.1011@example.test', true),
    ('DEMO-1012', 'Paul Schwarz', 'paul.schwarz.1012@example.test', true),
    ('DEMO-1013', 'Amelie Zimmermann', 'amelie.zimmermann.1013@example.test', true),
    ('DEMO-1014', 'Noah Braun', 'noah.braun.1014@example.test', true),
    ('DEMO-1015', 'Hannah Krueger', 'hannah.krueger.1015@example.test', true),
    ('DEMO-1016', 'Felix Hartmann', 'felix.hartmann.1016@example.test', true),
    ('DEMO-1017', 'Emma Lange', 'emma.lange.1017@example.test', true),
    ('DEMO-1018', 'Luis Werner', 'luis.werner.1018@example.test', true),
    ('DEMO-1019', 'Marie Schmitz', 'marie.schmitz.1019@example.test', true),
    ('DEMO-1020', 'Oskar Krause', 'oskar.krause.1020@example.test', true),
    ('DEMO-1021', 'Laura Meier', 'laura.meier.1021@example.test', true),
    ('DEMO-1022', 'Emil Lehmann', 'emil.lehmann.1022@example.test', true),
    ('DEMO-1023', 'Johanna Schmid', 'johanna.schmid.1023@example.test', true),
    ('DEMO-1024', 'Theo Schulze', 'theo.schulze.1024@example.test', true),
    ('DEMO-1025', 'Lina Maier', 'lina.maier.1025@example.test', true),
    ('DEMO-1026', 'David Keller', 'david.keller.1026@example.test', true),
    ('DEMO-1027', 'Charlotte Frank', 'charlotte.frank.1027@example.test', true),
    ('DEMO-1028', 'Anton Peters', 'anton.peters.1028@example.test', true),
    ('DEMO-1029', 'Ida Berger', 'ida.berger.1029@example.test', true),
    ('DEMO-1030', 'Jakob Roth', 'jakob.roth.1030@example.test', true),
    ('DEMO-1031', 'Mathilda Jansen', 'mathilda.jansen.1031@example.test', true),
    ('DEMO-1032', 'Samuel Lorenz', 'samuel.lorenz.1032@example.test', true),
    ('DEMO-1033', 'Frieda Graf', 'frieda.graf.1033@example.test', true),
    ('DEMO-1034', 'Vincent Neubert', 'vincent.neubert.1034@example.test', true),
    ('DEMO-1035', 'Nora Braun', 'nora.braun.1035@example.test', true),
    ('DEMO-1036', 'Tom Seidel', 'tom.seidel.1036@example.test', true),
    ('DEMO-1037', 'Elisa Busch', 'elisa.busch.1037@example.test', true),
    ('DEMO-1038', 'Mats Krueger', 'mats.krueger.1038@example.test', true),
    ('DEMO-1039', 'Greta Vogel', 'greta.vogel.1039@example.test', true),
    ('DEMO-1040', 'Erik Sommer', 'erik.sommer.1040@example.test', true),
    ('DEMO-1041', 'Valerie Otto', 'valerie.otto.1041@example.test', true),
    ('DEMO-1042', 'Max Brandt', 'max.brandt.1042@example.test', true),
    ('DEMO-1043', 'Lotta Fuchs', 'lotta.fuchs.1043@example.test', true),
    ('DEMO-1044', 'Daniel Schreiber', 'daniel.schreiber.1044@example.test', true),
    ('DEMO-1045', 'Zoe Winter', 'zoe.winter.1045@example.test', true),
    ('DEMO-1046', 'Moritz Haas', 'moritz.haas.1046@example.test', true),
    ('DEMO-1047', 'Pauline Dietrich', 'pauline.dietrich.1047@example.test', true),
    ('DEMO-1048', 'Linus Schwarz', 'linus.schwarz.1048@example.test', true),
    ('DEMO-1049', 'Amalia Frank', 'amalia.frank.1049@example.test', true),
    ('DEMO-1050', 'Jan Peters', 'jan.peters.1050@example.test', true);

insert into products (code, name, coverage_limit, premium, active)
select 'DEMO-COMPREHENSIVE', 'Privat-Komfortschutz', 100000.00, 49.90, true
where not exists (select 1 from products where code = 'DEMO-COMPREHENSIVE');

insert into products (code, name, coverage_limit, premium, active)
select 'AUTO-KOMFORT', 'Kfz-Versicherung Komfort', 120000.00, 684.00, true
where not exists (select 1 from products where code = 'AUTO-KOMFORT');

insert into products (code, name, coverage_limit, premium, active)
select 'HAUSRAT-PLUS', 'Hausratversicherung Plus', 100000.00, 129.00, true
where not exists (select 1 from products where code = 'HAUSRAT-PLUS');

insert into products (code, name, coverage_limit, premium, active)
select 'PRIVAT-HAFTPFLICHT', 'Private Haftpflichtversicherung', 10000000.00, 68.00, true
where not exists (select 1 from products where code = 'PRIVAT-HAFTPFLICHT');

insert into products (code, name, coverage_limit, premium, active)
select 'RISIKO-LEBEN', 'Risikolebensversicherung', 300000.00, 420.00, true
where not exists (select 1 from products where code = 'RISIKO-LEBEN');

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
) as t (code, claim_type) on t.code = p.code
on conflict do nothing;

insert into policies (customer_id, product_id, valid_from, valid_to, coverage_limit, premium, status, version)
select c.id, p.id,
       current_date - (mod(cast(substring(c.customer_number, 6) as integer), 120) + 165),
       current_date + (200 - mod(cast(substring(c.customer_number, 6) as integer), 120)),
       p.coverage_limit, p.premium, 'ACTIVE', 0
from customers c
join products p on p.code = case
    when c.customer_number = 'DEMO-1001' then 'DEMO-COMPREHENSIVE'
    when cast(substring(c.customer_number, 6) as integer) <= 1013 then 'AUTO-KOMFORT'
    when cast(substring(c.customer_number, 6) as integer) <= 1025 then 'HAUSRAT-PLUS'
    when cast(substring(c.customer_number, 6) as integer) <= 1037 then 'PRIVAT-HAFTPFLICHT'
    when cast(substring(c.customer_number, 6) as integer) <= 1049 then 'RISIKO-LEBEN'
    else 'AUTO-KOMFORT'
end
where c.customer_number between 'DEMO-1001' and 'DEMO-1050'
  and not exists (
      select 1 from policies existing
      where existing.customer_id = c.id and existing.product_id = p.id
  );

insert into policies (customer_id, product_id, valid_from, valid_to, coverage_limit, premium, status, version)
select c.id, p.id, current_date - 45, current_date + 320, p.coverage_limit, p.premium, 'ACTIVE', 0
from (
    values
        ('DEMO-1002', 'HAUSRAT-PLUS'),
        ('DEMO-1003', 'PRIVAT-HAFTPFLICHT'),
        ('DEMO-1004', 'RISIKO-LEBEN'),
        ('DEMO-1005', 'HAUSRAT-PLUS'),
        ('DEMO-1006', 'PRIVAT-HAFTPFLICHT'),
        ('DEMO-1007', 'RISIKO-LEBEN'),
        ('DEMO-1008', 'HAUSRAT-PLUS'),
        ('DEMO-1009', 'PRIVAT-HAFTPFLICHT'),
        ('DEMO-1010', 'RISIKO-LEBEN'),
        ('DEMO-1011', 'HAUSRAT-PLUS'),
        ('DEMO-1012', 'PRIVAT-HAFTPFLICHT'),
        ('DEMO-1013', 'RISIKO-LEBEN'),
        ('DEMO-1014', 'AUTO-KOMFORT'),
        ('DEMO-1015', 'RISIKO-LEBEN'),
        ('DEMO-1016', 'PRIVAT-HAFTPFLICHT')
) seed(customer_number, product_code)
join customers c on c.customer_number = seed.customer_number
join products p on p.code = seed.product_code
where not exists (
    select 1 from policies existing
    where existing.customer_id = c.id and existing.product_id = p.id
);

insert into policy_claim_types (policy_id, claim_type)
select po.id, pct.claim_type
from policies po
join product_claim_types pct on pct.product_id = po.product_id
on conflict do nothing;

insert into claims (policy_id, occurred_on, claim_type, description, amount, status, created_at, updated_at, version)
select p.id, current_date - 5, 'AUTO', 'Auffahrunfall auf der A2', 3200.50, 'RECEIVED',
       cast(current_date - 5 as timestamp), cast(current_date - 5 as timestamp), 0
from policies p
join customers c on c.id = p.customer_id
join products product on product.id = p.product_id
where c.customer_number = 'DEMO-1001'
  and product.code = 'DEMO-COMPREHENSIVE'
  and not exists (select 1 from claims where policy_id = p.id and description = 'Auffahrunfall auf der A2');

insert into claims (policy_id, occurred_on, claim_type, description, amount, status, created_at, updated_at, version)
select p.id, current_date - 3, 'LIABILITY', 'Wasserschaden in der Nachbarwohnung', 850.00, 'IN_REVIEW',
       cast(current_date - 3 as timestamp), cast(current_date - 2 as timestamp), 0
from policies p
join customers c on c.id = p.customer_id
join products product on product.id = p.product_id
where c.customer_number = 'DEMO-1001'
  and product.code = 'DEMO-COMPREHENSIVE'
  and not exists (select 1 from claims where policy_id = p.id and description = 'Wasserschaden in der Nachbarwohnung');

insert into claims (policy_id, occurred_on, claim_type, description, amount, status, created_at, updated_at, version)
select p.id, current_date - 1, 'AUTO', 'Parkschaden auf einem Supermarktparkplatz', 1200.00, 'RECEIVED',
       cast(current_date - 1 as timestamp), cast(current_date - 1 as timestamp), 0
from policies p
join customers c on c.id = p.customer_id
join products product on product.id = p.product_id
where c.customer_number = 'DEMO-1001'
  and product.code = 'DEMO-COMPREHENSIVE'
  and not exists (select 1 from claims where policy_id = p.id and description = 'Parkschaden auf einem Supermarktparkplatz');

insert into claims (policy_id, occurred_on, claim_type, description, amount, status, created_at, updated_at, version)
select p.id,
       current_date - (mod(cast(substring(c.customer_number, 6) as integer), 150) + 15),
       case product.code
           when 'AUTO-KOMFORT' then 'AUTO'
           when 'HAUSRAT-PLUS' then 'HOME'
           when 'PRIVAT-HAFTPFLICHT' then 'LIABILITY'
           when 'RISIKO-LEBEN' then 'LIFE'
       end,
       case product.code
           when 'AUTO-KOMFORT' then case mod(cast(substring(c.customer_number, 6) as integer), 3)
               when 0 then 'Auffahrunfall im Stadtverkehr'
               when 1 then 'Steinschlag an der Windschutzscheibe'
               else 'Parkschaden am abgestellten Fahrzeug'
           end
           when 'HAUSRAT-PLUS' then case mod(cast(substring(c.customer_number, 6) as integer), 3)
               when 0 then 'Leitungswasserschaden in der Küche'
               when 1 then 'Einbruch und beschädigte Wohnungstür'
               else 'Sturmschaden am Balkon'
           end
           when 'PRIVAT-HAFTPFLICHT' then case mod(cast(substring(c.customer_number, 6) as integer), 3)
               when 0 then 'Beschädigtes Mobiltelefon eines Dritten'
               when 1 then 'Wasserschaden in der Nachbarwohnung'
               else 'Beschädigtes Fahrrad bei einem Zusammenstoß'
           end
           else 'Leistungsantrag aus der Risikolebensversicherung'
       end,
       case product.code
           when 'AUTO-KOMFORT' then 450.00 + mod(cast(substring(c.customer_number, 6) as integer), 6) * 175.00
           when 'HAUSRAT-PLUS' then 700.00 + mod(cast(substring(c.customer_number, 6) as integer), 6) * 850.00
           when 'PRIVAT-HAFTPFLICHT' then 320.00 + mod(cast(substring(c.customer_number, 6) as integer), 6) * 950.00
           else 25000.00 + mod(cast(substring(c.customer_number, 6) as integer), 6) * 5000.00
       end,
       case mod(cast(substring(c.customer_number, 6) as integer), 4)
           when 0 then 'RECEIVED'
           when 1 then 'IN_REVIEW'
           when 2 then 'APPROVED'
           else 'REJECTED'
       end,
       cast(current_date - (mod(cast(substring(c.customer_number, 6) as integer), 150) + 10) as timestamp),
       cast(current_date - (mod(cast(substring(c.customer_number, 6) as integer), 150) + 3) as timestamp),
       0
from customers c
join products product on product.code = case
    when cast(substring(c.customer_number, 6) as integer) <= 1013 then 'AUTO-KOMFORT'
    when cast(substring(c.customer_number, 6) as integer) <= 1025 then 'HAUSRAT-PLUS'
    when cast(substring(c.customer_number, 6) as integer) <= 1037 then 'PRIVAT-HAFTPFLICHT'
    else 'RISIKO-LEBEN'
end
join policies p on p.customer_id = c.id and p.product_id = product.id
where c.customer_number between 'DEMO-1002' and 'DEMO-1050'
  and mod(cast(substring(c.customer_number, 6) as integer), 2) = 0
  and not exists (
      select 1 from claims existing
      where existing.policy_id = p.id and existing.description = case product.code
          when 'AUTO-KOMFORT' then case mod(cast(substring(c.customer_number, 6) as integer), 3)
              when 0 then 'Auffahrunfall im Stadtverkehr'
              when 1 then 'Steinschlag an der Windschutzscheibe'
              else 'Parkschaden am abgestellten Fahrzeug'
          end
          when 'HAUSRAT-PLUS' then case mod(cast(substring(c.customer_number, 6) as integer), 3)
              when 0 then 'Leitungswasserschaden in der Küche'
              when 1 then 'Einbruch und beschädigte Wohnungstür'
              else 'Sturmschaden am Balkon'
          end
          when 'PRIVAT-HAFTPFLICHT' then case mod(cast(substring(c.customer_number, 6) as integer), 3)
              when 0 then 'Beschädigtes Mobiltelefon eines Dritten'
              when 1 then 'Wasserschaden in der Nachbarwohnung'
              else 'Beschädigtes Fahrrad bei einem Zusammenstoß'
          end
          else 'Leistungsantrag aus der Risikolebensversicherung'
      end
  );

insert into invoices (policy_id, customer_id, amount, currency, status)
select p.id, p.customer_id, p.premium, 'EUR',
       case when mod(cast(substring(c.customer_number, 6) as integer), 3) = 0 then 'PAID' else 'OPEN' end
from policies p
join customers c on c.id = p.customer_id
where not exists (select 1 from invoices existing where existing.policy_id = p.id);

insert into payouts (claim_id, policy_id, amount, currency, status, version)
select c.id, c.policy_id, c.amount, 'EUR', 'EXECUTED', 0
from claims c
where c.status = 'APPROVED'
  and not exists (select 1 from payouts existing where existing.claim_id = c.id);

-- Annual aggregate (mirrors Flyway V16): private liability pays at most twice the
-- coverage limit per policy year. Written H2-compatible (no UPDATE ... FROM).
update products set annual_aggregate_factor = 2 where code = 'PRIVAT-HAFTPFLICHT';

update policies
set annual_aggregate_limit = coverage_limit
    * (select pr.annual_aggregate_factor from products pr where pr.id = policies.product_id)
where product_id in (select pr.id from products pr where pr.annual_aggregate_factor is not null);

-- Cancellations with pro-rata credit notes (mirrors CreditNote.forCancellation, section 39 VVG):
-- eight policies without claims, spread over several customers and products, were cancelled in
-- the past. Each credit note refunds the premium for the days after the last covered day.
-- Idempotent: only ACTIVE policies are cancelled and a policy gets at most one credit note.
update policies p
set status = 'CANCELLED',
    cancelled_on = current_date - (mod(cast(substring(c.customer_number, 6) as integer), 7) * 6 + 8),
    version = p.version + 1
from customers c
where c.id = p.customer_id
  and p.status = 'ACTIVE'
  and cast(substring(c.customer_number, 6) as integer) between 1011 and 1050
  and mod(cast(substring(c.customer_number, 6) as integer), 5) = 2
  and not exists (select 1 from claims cl where cl.policy_id = p.id);

insert into credit_notes (policy_id, customer_id, amount, currency, credited_days, term_days, created_at)
select p.id, p.customer_id,
       round(p.premium * (p.valid_to - p.cancelled_on) / (p.valid_to - p.valid_from + 1), 2),
       'EUR',
       p.valid_to - p.cancelled_on,
       p.valid_to - p.valid_from + 1,
       cast(p.cancelled_on + time '10:00' as timestamp with time zone)
from policies p
where p.status = 'CANCELLED'
  and p.cancelled_on >= p.valid_from
  and p.cancelled_on < p.valid_to
  and not exists (select 1 from credit_notes existing where existing.policy_id = p.id);

-- Audit history of the demo records (mirrors Flyway V22).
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
