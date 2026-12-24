-- Client phones follow the same rule as user phones: stored as the 8 Honduran digits,
-- formatted by the API as 9999-9999.

-- Normalize the phones already saved, such as '+504 9999-0000' or '9999-0000'.
UPDATE clients
SET phone = right(regexp_replace(phone, '[^0-9]', '', 'g'), 8)
WHERE phone !~ '^[0-9]{8}$'
  AND regexp_replace(phone, '[^0-9]', '', 'g') ~ '^(504)?[0-9]{8}$';

-- Every new or edited client must have 8 digits. NOT VALID keeps old records that could not be
-- normalized; they are corrected the next time someone edits that client.
ALTER TABLE clients ADD CONSTRAINT clients_phone_digits_check
    CHECK (phone ~ '^[0-9]{8}$') NOT VALID;
