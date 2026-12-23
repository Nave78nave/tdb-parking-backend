-- Existing windows keep tatkal off, so their behaviour does not change.
ALTER TABLE parking_window ADD COLUMN tatkal_enabled BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE parking_window ADD COLUMN tatkal_available INT DEFAULT 0 NOT NULL;
ALTER TABLE parking_window ADD COLUMN tatkal_sold INT DEFAULT 0 NOT NULL;

ALTER TABLE parking_window DROP CONSTRAINT ck_window_sold;
ALTER TABLE parking_window
    ADD CONSTRAINT ck_window_sold CHECK (sold >= 0 AND sold + tatkal_sold <= capacity);
ALTER TABLE parking_window
    ADD CONSTRAINT ck_window_tatkal CHECK (tatkal_sold >= 0 AND tatkal_sold <= tatkal_available);
