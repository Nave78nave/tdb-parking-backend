CREATE TABLE receipt_counter (
    ground_code    VARCHAR(5) NOT NULL,
    financial_year VARCHAR(7) NOT NULL,
    last_seq       INT        NOT NULL,
    PRIMARY KEY (ground_code, financial_year)
);

-- Bookings made before receipt numbers existed keep none.
ALTER TABLE booking ADD COLUMN receipt_no VARCHAR(30);
ALTER TABLE booking ADD CONSTRAINT uq_booking_receipt_no UNIQUE (receipt_no);
