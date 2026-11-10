CREATE TABLE photos (
    id UUID PRIMARY KEY,
    request_id UUID NOT NULL UNIQUE,
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    rental_id UUID REFERENCES rentals(id),
    rental_item_id UUID,
    photo_type VARCHAR(20) NOT NULL CHECK (photo_type IN ('EQUIPMENT','DELIVERY','RETURN')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING','READY','SUPERSEDED','EXPIRED')),
    staging_key VARCHAR(500) NOT NULL UNIQUE,
    object_key VARCHAR(500) NOT NULL UNIQUE,
    content_type VARCHAR(30) NOT NULL CHECK (content_type IN ('image/jpeg','image/png','image/webp')),
    file_size BIGINT NOT NULL CHECK (file_size > 0 AND file_size <= 2097152),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    confirmed_at TIMESTAMPTZ,
    cleanup_pending BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (rental_item_id, rental_id, equipment_id)
        REFERENCES rental_items(id, rental_id, equipment_id),
    CHECK ((photo_type = 'EQUIPMENT' AND rental_id IS NULL AND rental_item_id IS NULL)
        OR (photo_type IN ('DELIVERY','RETURN') AND rental_id IS NOT NULL AND rental_item_id IS NOT NULL))
);
CREATE UNIQUE INDEX uq_equipment_current_photo ON photos(equipment_id)
    WHERE photo_type = 'EQUIPMENT' AND status = 'READY';
CREATE INDEX idx_photo_evidence ON photos(rental_item_id, created_at, id) WHERE status = 'READY';
CREATE INDEX idx_photo_cleanup ON photos(status, expires_at);

ALTER TABLE audit_logs DROP CONSTRAINT audit_logs_entity_type_check;
ALTER TABLE audit_logs ADD CONSTRAINT audit_logs_entity_type_check CHECK
    (entity_type IN ('EQUIPMENT','RENTAL','PAYMENT','RENTAL_EXTENSION','MAINTENANCE_PERIOD','EQUIPMENT_NOTE','RENTAL_NOTE','PHOTO'));
