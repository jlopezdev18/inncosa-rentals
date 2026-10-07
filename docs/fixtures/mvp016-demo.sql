-- Fixtures ONLY for the disposable mvp016_verification database.
BEGIN;
DO $$ BEGIN
    IF current_database() <> 'mvp016_verification' THEN RAISE EXCEPTION 'Wrong verification database'; END IF;
END $$;
TRUNCATE TABLE audit_logs, clients, equipment, rentals, rental_items CASCADE;

INSERT INTO clients (id, name, identity_number, phone, created_at, created_by, updated_at, updated_by)
VALUES ('10000000-0000-0000-0000-000000000001', 'Cliente demostración MVP016', 'MVP016-DEMO-1', '9999-0016', now(), 'verification', now(), 'verification'),
       ('10000000-0000-0000-0000-000000000002', 'Segundo cliente MVP016', 'MVP016-DEMO-2', '9999-0017', now(), 'verification', now(), 'verification');

INSERT INTO equipment (id, code, name, description, status, created_at, created_by, updated_at, updated_by)
SELECT ('20000000-0000-0000-0000-' || lpad(n::text, 12, '0'))::uuid, 'DEMO-' || lpad(n::text, 3, '0'),
       CASE n WHEN 1 THEN 'Taladro activo' WHEN 2 THEN 'Mezcladora con extensión' WHEN 3 THEN 'Generador atrasado'
              WHEN 4 THEN 'Compresor reservado futuro' WHEN 5 THEN 'Sierra borrador' WHEN 6 THEN 'Pulidora devuelta'
              WHEN 7 THEN 'Bomba cancelada' WHEN 8 THEN 'Soldadora mantenimiento' ELSE 'Máquina libre ' || n END,
       'Fixture aislado de reportes', CASE WHEN n <= 3 THEN 'RENTED' ELSE 'AVAILABLE' END,
       now(), 'verification', now(), 'verification' FROM generate_series(1, 35) n;

INSERT INTO rentals (id, client_id, status, currency, created_at, created_by, updated_at, updated_by)
SELECT ('30000000-0000-0000-0000-' || lpad(n::text, 12, '0'))::uuid,
       CASE WHEN n = 3 THEN '10000000-0000-0000-0000-000000000002'::uuid ELSE '10000000-0000-0000-0000-000000000001'::uuid END,
       CASE n WHEN 1 THEN 'ACTIVE' WHEN 2 THEN 'OVERDUE' WHEN 3 THEN 'RESERVED' WHEN 4 THEN 'DRAFT'
              WHEN 5 THEN 'RETURNED' ELSE 'CANCELLED' END,
       'HNL', now() - n * interval '1 hour', 'verification', now(), 'verification' FROM generate_series(1, 6) n;

WITH fixture(n, rental_n, price, status, start_offset, end_offset, actual_offset) AS (
 VALUES (1,1,1000,'ACTIVE',-3,1,null), (2,1,500,'ACTIVE',-3,3,null), (3,2,300,'OVERDUE',-5,-1,null),
        (4,3,200,'RESERVED',4,6,null), (5,4,100,'DRAFT',0,2,null), (6,5,80,'RETURNED',-5,-2,-2), (7,6,50,'CANCELLED',0,2,null)
), today AS (SELECT (current_timestamp AT TIME ZONE 'America/Tegucigalpa')::date d)
INSERT INTO rental_items (id, rental_id, equipment_id, item_position, pricing_type, unit_price, quantity,
                         agreed_price, start_date, expected_return_date, actual_return_date, status,
                         created_at, created_by, updated_at, updated_by)
SELECT ('40000000-0000-0000-0000-' || lpad(n::text,12,'0'))::uuid,
       ('30000000-0000-0000-0000-' || lpad(rental_n::text,12,'0'))::uuid,
       ('20000000-0000-0000-0000-' || lpad(n::text,12,'0'))::uuid,
       CASE WHEN n = 2 THEN 1 ELSE 0 END, 'FIXED', price, 1, price, d+start_offset, d+end_offset,
       d+actual_offset, status, now(), 'verification', now(), 'verification' FROM fixture CROSS JOIN today;

WITH today AS (SELECT (current_timestamp AT TIME ZONE 'America/Tegucigalpa')::date d)
INSERT INTO rental_extensions (id, rental_item_id, request_id, previous_return_date, new_return_date,
                               additional_price, reason, created_at, created_by)
SELECT gen_random_uuid(), '40000000-0000-0000-0000-000000000002'::uuid, gen_random_uuid(), d+1,d+2,125,'Fixture',now(),'verification' FROM today
UNION ALL
SELECT gen_random_uuid(), '40000000-0000-0000-0000-000000000002'::uuid, gen_random_uuid(), d+2,d+3,0,'Fixture gratuita',now(),'verification' FROM today;

WITH fixture(rental_n, amount, method, status, date_offset) AS (
 VALUES (1,200,'CASH','RECORDED',0), (1,125,'TRANSFER','RECORDED',0), (1,200,'CREDIT','RECORDED',0),
        (1,15,'CARD','VOIDED',0), (2,50,'CARD','RECORDED',0), (4,20,'OTHER','RECORDED',0), (6,10,'CASH','RECORDED',0)
), today AS (SELECT (current_timestamp AT TIME ZONE 'America/Tegucigalpa')::date d)
INSERT INTO payments (id, rental_id, request_id, amount, payment_method, reference, payment_date,
                      status, created_at, created_by, voided_at, voided_by, void_reason)
SELECT gen_random_uuid(), ('30000000-0000-0000-0000-' || lpad(rental_n::text,12,'0'))::uuid,
       gen_random_uuid(), amount, method, 'DEMO-RECIBO', d+date_offset, status, now(), 'verification',
       CASE WHEN status='VOIDED' THEN now() END, CASE WHEN status='VOIDED' THEN 'verification' END,
       CASE WHEN status='VOIDED' THEN 'Fixture anulado' END FROM fixture CROSS JOIN today;

INSERT INTO maintenance_periods (id, equipment_id, start_date, end_date, reason,
                                created_at, created_by, updated_at, updated_by)
VALUES (gen_random_uuid(), '20000000-0000-0000-0000-000000000008',
        (current_timestamp AT TIME ZONE 'America/Tegucigalpa')::date,
        (current_timestamp AT TIME ZONE 'America/Tegucigalpa')::date+2,
        'Fixture mantenimiento', now(),'verification',now(),'verification');
COMMIT;
