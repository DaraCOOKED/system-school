ALTER TABLE material_requests
    ADD COLUMN requester_email VARCHAR(254) NULL,
    ADD COLUMN approval_instructions VARCHAR(2000) NULL;
UPDATE material_requests r JOIN users u ON u.id = r.requester_id SET r.requester_email = u.email;
ALTER TABLE material_requests MODIFY requester_email VARCHAR(254) NOT NULL;
ALTER TABLE email_notifications
    MODIFY status ENUM('PENDING', 'SENDING', 'SENT', 'FAILED') NOT NULL DEFAULT 'PENDING',
    ADD COLUMN provider_message_id VARCHAR(255) NULL,
    ADD COLUMN provider_payload MEDIUMTEXT NULL,
    ADD COLUMN idempotency_key VARCHAR(100) NULL,
    ADD COLUMN first_attempt_at DATETIME(6) NULL;
UPDATE email_notifications SET idempotency_key = UUID();
ALTER TABLE email_notifications
    MODIFY idempotency_key VARCHAR(100) NOT NULL DEFAULT (UUID()),
    ADD CONSTRAINT uq_notification_idempotency UNIQUE (idempotency_key);
