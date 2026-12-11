ALTER TABLE material_requests
    ADD COLUMN pickup_at DATETIME(6) NULL AFTER decided_at;
