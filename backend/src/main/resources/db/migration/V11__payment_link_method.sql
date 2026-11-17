-- Adds "payment link" as a payment method.
DO $$
DECLARE
    constraint_name text;
BEGIN
    FOR constraint_name IN
        SELECT conname FROM pg_constraint
        WHERE conrelid = 'payments'::regclass AND contype = 'c'
          AND pg_get_constraintdef(oid) LIKE '%payment_method%'
    LOOP
        EXECUTE format('ALTER TABLE payments DROP CONSTRAINT %I', constraint_name);
    END LOOP;
END $$;

ALTER TABLE payments ADD CONSTRAINT payments_payment_method_check
    CHECK (payment_method IN ('CASH', 'TRANSFER', 'CARD', 'PAYMENT_LINK', 'CREDIT', 'OTHER'));
