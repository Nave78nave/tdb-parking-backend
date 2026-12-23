ALTER TABLE parking_window
    ADD CONSTRAINT ck_window_sold CHECK (sold >= 0 AND sold <= capacity);
