CREATE TABLE rentals (
    id UUID PRIMARY KEY,
    client_id UUID NOT NULL REFERENCES clients(id),
    status VARCHAR(30) NOT NULL CHECK (status IN ('DRAFT', 'RESERVED')),
    currency VARCHAR(3) NOT NULL CHECK (currency = 'HNL'),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by VARCHAR(120) NOT NULL
);

CREATE TABLE rental_items (
    id UUID PRIMARY KEY,
    rental_id UUID NOT NULL REFERENCES rentals(id),
    equipment_id UUID NOT NULL REFERENCES equipment(id),
    item_position INTEGER NOT NULL CHECK (item_position >= 0),
    pricing_type VARCHAR(30) NOT NULL CHECK (pricing_type IN ('DAILY', 'WEEKLY', 'MONTHLY', 'FIXED')),
    unit_price NUMERIC(14, 2) NOT NULL CHECK (unit_price > 0),
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 1000000),
    agreed_price NUMERIC(21, 2) NOT NULL,
    start_date DATE NOT NULL,
    expected_return_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (status IN ('DRAFT', 'RESERVED')),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by VARCHAR(120) NOT NULL,
    UNIQUE (rental_id, equipment_id),
    UNIQUE (rental_id, item_position),
    CHECK (expected_return_date >= start_date),
    CHECK (pricing_type <> 'FIXED' OR quantity = 1),
    CHECK (agreed_price = unit_price * quantity)
);

CREATE INDEX idx_rentals_client ON rentals(client_id);
CREATE INDEX idx_rentals_created ON rentals(created_at DESC, id DESC);
CREATE INDEX idx_rental_items_equipment ON rental_items(equipment_id);
