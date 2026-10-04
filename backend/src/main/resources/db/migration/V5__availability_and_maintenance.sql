ALTER TABLE rentals DROP CONSTRAINT rentals_status_check;
ALTER TABLE rentals ADD CONSTRAINT rentals_status_check CHECK (
    status IN ('DRAFT', 'RESERVED', 'ACTIVE', 'OVERDUE', 'RETURNED', 'CANCELLED')
);
ALTER TABLE rental_items DROP CONSTRAINT rental_items_status_check;
ALTER TABLE rental_items ADD CONSTRAINT rental_items_status_check CHECK (
    status IN ('DRAFT', 'RESERVED', 'ACTIVE', 'OVERDUE', 'RETURNED', 'CANCELLED')
);
ALTER TABLE rental_items ADD COLUMN actual_return_date DATE;
ALTER TABLE rental_items ADD CONSTRAINT rental_items_actual_return_check CHECK (
    actual_return_date IS NULL OR actual_return_date >= start_date
);

CREATE TABLE maintenance_periods (
    id UUID PRIMARY KEY,
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason VARCHAR(2000) NOT NULL CHECK (length(trim(reason)) > 0),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by VARCHAR(120) NOT NULL,
    cancelled_at TIMESTAMPTZ,
    CHECK (end_date >= start_date)
);

CREATE INDEX idx_rental_items_availability ON rental_items (equipment_id, status, start_date, expected_return_date);
CREATE INDEX idx_maintenance_availability ON maintenance_periods (equipment_id, start_date, end_date)
    WHERE cancelled_at IS NULL;
