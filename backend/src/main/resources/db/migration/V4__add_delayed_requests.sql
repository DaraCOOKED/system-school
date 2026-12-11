ALTER TABLE material_requests
    DROP CHECK chk_requests_decision,
    MODIFY status ENUM('PENDING', 'APPROVED', 'DELAYED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    ADD COLUMN delay_reason VARCHAR(500) NULL,
    ADD COLUMN expected_availability DATE NULL,
    ADD COLUMN delayed_by BIGINT NULL,
    ADD COLUMN delayed_at DATETIME(6) NULL,
    ADD CONSTRAINT fk_requests_delayer FOREIGN KEY (delayed_by) REFERENCES users (id),
    ADD CONSTRAINT chk_requests_decision CHECK (
        (status = 'PENDING' AND decided_at IS NULL AND rejection_reason IS NULL AND delayed_at IS NULL)
        OR (status = 'DELAYED' AND decided_at IS NULL AND rejection_reason IS NULL
            AND delayed_by IS NOT NULL AND delayed_at IS NOT NULL
            AND delay_reason IS NOT NULL AND CHAR_LENGTH(TRIM(delay_reason)) BETWEEN 5 AND 500)
        OR (status = 'APPROVED' AND decided_at IS NOT NULL AND rejection_reason IS NULL)
        OR (status = 'REJECTED' AND decided_at IS NOT NULL AND rejection_reason IS NOT NULL
            AND CHAR_LENGTH(TRIM(rejection_reason)) BETWEEN 5 AND 500)
    );

ALTER TABLE email_notifications
    MODIFY notification_type ENUM('APPROVED', 'DELAYED', 'REJECTED') NOT NULL;
