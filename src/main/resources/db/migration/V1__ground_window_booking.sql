CREATE TABLE parking_ground (
    id                     UUID PRIMARY KEY,
    code                   VARCHAR(5)   NOT NULL,
    name                   VARCHAR(100) NOT NULL,
    base_camp              VARCHAR(100) NOT NULL,
    total_spaces           INT          NOT NULL,
    default_window_minutes INT          NOT NULL,
    status                 VARCHAR(10)  NOT NULL,
    created_at             TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at             TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_ground_code UNIQUE (code),
    CONSTRAINT ck_ground_total_spaces CHECK (total_spaces > 0),
    CONSTRAINT ck_ground_default_minutes CHECK (default_window_minutes > 0)
);

CREATE TABLE parking_window (
    id          UUID PRIMARY KEY,
    ground_id   UUID NOT NULL REFERENCES parking_ground (id),
    window_date DATE NOT NULL,
    start_time  TIME NOT NULL,
    end_time    TIME NOT NULL,
    capacity    INT  NOT NULL,
    sold        INT  NOT NULL,
    CONSTRAINT uq_window_start UNIQUE (ground_id, window_date, start_time),
    CONSTRAINT ck_window_capacity CHECK (capacity > 0),
    CONSTRAINT ck_window_times CHECK (end_time > start_time)
);
