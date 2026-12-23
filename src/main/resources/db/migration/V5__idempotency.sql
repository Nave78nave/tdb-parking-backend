-- The response columns are empty only while the first request is still being processed.
CREATE TABLE idempotency_record (
    idem_key        VARCHAR(36) PRIMARY KEY,
    request_hash    VARCHAR(64) NOT NULL,
    response_status INT,
    response_body   CLOB,
    booking_id      UUID REFERENCES booking (id),
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL
);
