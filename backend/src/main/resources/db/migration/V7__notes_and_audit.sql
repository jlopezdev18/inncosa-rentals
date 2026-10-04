CREATE TABLE equipment_notes (
    id UUID PRIMARY KEY,
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    request_id UUID NOT NULL,
    creation_fingerprint VARCHAR(64) NOT NULL,
    description VARCHAR(2000) NOT NULL CHECK (length(trim(description)) > 0),
    event_date DATE NOT NULL,
    note_type VARCHAR(30) NOT NULL CHECK (note_type IN ('GENERAL','MAINTENANCE','DAMAGE','REPAIR','OBSERVATION','RENTAL','AVAILABILITY')),
    version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by VARCHAR(120) NOT NULL,
    UNIQUE (equipment_id, request_id)
);
CREATE INDEX idx_equipment_notes_history ON equipment_notes(equipment_id, event_date DESC, created_at DESC, id DESC);

ALTER TABLE rental_items ADD CONSTRAINT uq_item_note_context UNIQUE (id, rental_id, equipment_id);
CREATE TABLE rental_notes (
    id UUID PRIMARY KEY,
    rental_id UUID NOT NULL REFERENCES rentals(id),
    rental_item_id UUID,
    original_rental_item_id UUID,
    equipment_id UUID REFERENCES equipment(id),
    equipment_code VARCHAR(20),
    equipment_name VARCHAR(120),
    request_id UUID NOT NULL,
    creation_fingerprint VARCHAR(64) NOT NULL,
    description VARCHAR(2000) NOT NULL CHECK (length(trim(description)) > 0),
    event_date DATE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by VARCHAR(120) NOT NULL,
    UNIQUE (rental_id, request_id),
    FOREIGN KEY (rental_item_id, rental_id, equipment_id)
        REFERENCES rental_items(id, rental_id, equipment_id) ON DELETE SET NULL (rental_item_id),
    CHECK ((original_rental_item_id IS NULL AND rental_item_id IS NULL AND equipment_id IS NULL
                AND equipment_code IS NULL AND equipment_name IS NULL)
        OR (original_rental_item_id IS NOT NULL AND equipment_id IS NOT NULL
                AND equipment_code IS NOT NULL AND equipment_name IS NOT NULL)),
    CHECK (rental_item_id IS NULL OR rental_item_id = original_rental_item_id)
);
CREATE INDEX idx_rental_notes_history ON rental_notes(rental_id, event_date DESC, created_at DESC, id DESC);
CREATE INDEX idx_rental_notes_item ON rental_notes(rental_item_id);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    actor VARCHAR(120) NOT NULL,
    action VARCHAR(30) NOT NULL CHECK (action IN ('CREATE','UPDATE','STATUS_CHANGE','CONFIRM','VOID','EXTEND','CANCEL')),
    entity_type VARCHAR(30) NOT NULL CHECK (entity_type IN ('EQUIPMENT','RENTAL','PAYMENT','RENTAL_EXTENSION','MAINTENANCE_PERIOD','EQUIPMENT_NOTE','RENTAL_NOTE')),
    entity_id UUID NOT NULL,
    equipment_id UUID,
    rental_id UUID,
    occurred_at TIMESTAMPTZ NOT NULL,
    changed_fields TEXT NOT NULL,
    previous_values TEXT NOT NULL,
    new_values TEXT NOT NULL
);
CREATE INDEX idx_audit_timestamp ON audit_logs(occurred_at DESC, id DESC);
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id, occurred_at DESC, id DESC);
CREATE INDEX idx_audit_action ON audit_logs(action, occurred_at DESC, id DESC);

-- Import only provable legacy transitions. Free-form reasons stay in the historical table.
INSERT INTO audit_logs(id, actor, action, entity_type, entity_id, rental_id, occurred_at,
    changed_fields, previous_values, new_values)
SELECT a.id, a.created_by, 'VOID', 'PAYMENT', a.payment_id, p.rental_id, a.created_at,
    '["status"]', '{"status":"RECORDED"}', '{"status":"VOIDED"}'
FROM payment_void_audits a JOIN payments p ON p.id = a.payment_id;
