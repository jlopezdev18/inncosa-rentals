CREATE SEQUENCE equipment_code_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE equipment (
    id UUID PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    brand VARCHAR(120),
    model VARCHAR(120),
    year INTEGER,
    status VARCHAR(30) NOT NULL,
    main_photo_key VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    updated_by VARCHAR(120) NOT NULL,
    CONSTRAINT equipment_status_check CHECK (
        status IN ('AVAILABLE', 'RESERVED', 'RENTED', 'MAINTENANCE', 'INACTIVE')
    ),
    CONSTRAINT equipment_year_check CHECK (
        year IS NULL OR year >= 1900
    )
);

CREATE INDEX idx_equipment_status ON equipment (status);
CREATE INDEX idx_equipment_code ON equipment (code);
