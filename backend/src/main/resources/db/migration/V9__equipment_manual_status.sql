-- RESERVED and RENTED are now derived from confirmed rentals and never stored.
-- Only AVAILABLE, MAINTENANCE and INACTIVE remain manual states.
UPDATE equipment SET status = 'AVAILABLE' WHERE status IN ('RESERVED', 'RENTED');
