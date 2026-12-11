ALTER TABLE material_requests
    ADD COLUMN you_are VARCHAR(100) NULL,
    ADD COLUMN student_class VARCHAR(255) NULL,
    ADD COLUMN section VARCHAR(100) NULL,
    ADD COLUMN other_remarks TEXT NULL;
