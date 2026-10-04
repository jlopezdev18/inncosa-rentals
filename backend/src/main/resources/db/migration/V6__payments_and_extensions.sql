CREATE TABLE payments (
    id UUID PRIMARY KEY,
    rental_id UUID NOT NULL REFERENCES rentals(id),
    request_id UUID NOT NULL,
    amount NUMERIC(23, 2) NOT NULL CHECK (amount > 0),
    payment_method VARCHAR(30) NOT NULL CHECK (payment_method IN ('CASH', 'TRANSFER', 'CARD', 'CREDIT', 'OTHER')),
    reference VARCHAR(200),
    payment_date DATE NOT NULL,
    notes VARCHAR(2000),
    status VARCHAR(30) NOT NULL CHECK (status IN ('RECORDED', 'VOIDED')),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    voided_at TIMESTAMPTZ,
    voided_by VARCHAR(120),
    void_reason VARCHAR(2000),
    UNIQUE (rental_id, request_id),
    CHECK ((status = 'RECORDED' AND voided_at IS NULL AND voided_by IS NULL AND void_reason IS NULL)
        OR (status = 'VOIDED' AND voided_at IS NOT NULL AND voided_by IS NOT NULL
            AND void_reason IS NOT NULL AND length(trim(void_reason)) > 0))
);
CREATE INDEX idx_payments_rental ON payments(rental_id, created_at, id);

CREATE TABLE rental_extensions (
    id UUID PRIMARY KEY,
    rental_item_id UUID NOT NULL REFERENCES rental_items(id),
    request_id UUID NOT NULL,
    previous_return_date DATE NOT NULL,
    new_return_date DATE NOT NULL CHECK (new_return_date > previous_return_date),
    additional_price NUMERIC(23, 2) NOT NULL CHECK (additional_price >= 0),
    reason VARCHAR(2000) NOT NULL CHECK (length(trim(reason)) > 0),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    UNIQUE (rental_item_id, request_id)
);
CREATE INDEX idx_extensions_item ON rental_extensions(rental_item_id, created_at, id);

CREATE TABLE payment_void_audits (
    id UUID PRIMARY KEY,
    payment_id UUID NOT NULL UNIQUE REFERENCES payments(id),
    previous_status VARCHAR(30) NOT NULL CHECK (previous_status = 'RECORDED'),
    new_status VARCHAR(30) NOT NULL CHECK (new_status = 'VOIDED'),
    reason VARCHAR(2000) NOT NULL CHECK (length(trim(reason)) > 0),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL
);
