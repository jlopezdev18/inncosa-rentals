CREATE TABLE clients (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    identity_number VARCHAR(30) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    address VARCHAR(500) NOT NULL,
    rtn VARCHAR(30),
    email VARCHAR(254),
    notes VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by VARCHAR(120) NOT NULL
);

CREATE INDEX idx_clients_name ON clients (name);
