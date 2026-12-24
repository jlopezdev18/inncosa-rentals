-- The rental value is now entered as a total and the quantity is derived from the dates,
-- so agreed_price no longer has to equal unit_price * quantity; unit_price stays as a reference.
DO $$
DECLARE
    constraint_name text;
BEGIN
    FOR constraint_name IN
        SELECT conname FROM pg_constraint
        WHERE conrelid = 'rental_items'::regclass AND contype = 'c'
          AND pg_get_constraintdef(oid) LIKE '%agreed_price%unit_price%'
    LOOP
        EXECUTE format('ALTER TABLE rental_items DROP CONSTRAINT %I', constraint_name);
    END LOOP;
END $$;

ALTER TABLE rental_items ADD CONSTRAINT rental_items_agreed_price_positive CHECK (agreed_price > 0);
