CREATE TABLE booking (
    id           UUID PRIMARY KEY,
    window_id    UUID         NOT NULL REFERENCES parking_window (id),
    pilgrim_name VARCHAR(100) NOT NULL,
    phone        VARCHAR(15)  NOT NULL,
    spaces       INT          NOT NULL,
    booking_type VARCHAR(10)  NOT NULL,
    status       VARCHAR(12)  NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_booking_spaces CHECK (spaces > 0)
);

CREATE TABLE booking_vehicle (
    booking_id  UUID        NOT NULL REFERENCES booking (id),
    position    INT         NOT NULL,
    vehicle_reg VARCHAR(12) NOT NULL,
    PRIMARY KEY (booking_id, position),
    CONSTRAINT uq_booking_vehicle UNIQUE (booking_id, vehicle_reg)
);
