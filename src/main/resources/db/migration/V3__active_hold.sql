CREATE TABLE active_hold (
    id         UUID PRIMARY KEY,
    key_type   VARCHAR(10) NOT NULL,
    key_value  VARCHAR(15) NOT NULL,
    booking_id UUID        NOT NULL REFERENCES booking (id),
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_active_hold UNIQUE (key_type, key_value)
);
