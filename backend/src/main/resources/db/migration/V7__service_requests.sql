CREATE TABLE service_requests (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    service_code ENUM('event-support', 'archived-files', 'copying') NOT NULL,
    requester_id BIGINT NOT NULL,
    requester_name VARCHAR(255) NOT NULL,
    requester_email VARCHAR(254) NOT NULL,
    summary VARCHAR(255) NOT NULL,
    answers JSON NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    decision_reason VARCHAR(500) NULL,
    decided_by BIGINT NULL,
    decided_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX idx_service_requests_code_status_created (service_code, status, created_at),
    INDEX idx_service_requests_requester (requester_id),
    CONSTRAINT fk_service_requests_requester FOREIGN KEY (requester_id) REFERENCES users(id),
    CONSTRAINT fk_service_requests_decider FOREIGN KEY (decided_by) REFERENCES users(id),
    CONSTRAINT chk_service_requests_decision CHECK (
        (status = 'PENDING' AND decided_at IS NULL AND decided_by IS NULL AND decision_reason IS NULL)
        OR (status = 'APPROVED' AND decided_at IS NOT NULL AND decided_by IS NOT NULL)
        OR (status = 'REJECTED' AND decided_at IS NOT NULL AND decided_by IS NOT NULL
            AND decision_reason IS NOT NULL AND CHAR_LENGTH(TRIM(decision_reason)) BETWEEN 5 AND 500)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE service_request_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL,
    reason VARCHAR(500) NULL,
    actor_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_service_history_request (request_id, created_at),
    CONSTRAINT fk_service_history_request FOREIGN KEY (request_id) REFERENCES service_requests(id),
    CONSTRAINT fk_service_history_actor FOREIGN KEY (actor_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE service_request_notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    recipient_email VARCHAR(254) NOT NULL,
    status ENUM('PENDING', 'SENDING', 'SENT', 'FAILED') NOT NULL DEFAULT 'PENDING',
    provider_payload MEDIUMTEXT NULL,
    idempotency_key VARCHAR(100) NOT NULL DEFAULT (UUID()),
    provider_message_id VARCHAR(255) NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    first_attempt_at DATETIME(6) NULL,
    last_error VARCHAR(500) NULL,
    sent_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_service_notification_request UNIQUE(request_id),
    CONSTRAINT uq_service_notification_key UNIQUE(idempotency_key),
    CONSTRAINT fk_service_notification_request FOREIGN KEY(request_id) REFERENCES service_requests(id),
    CONSTRAINT chk_service_notification_attempts CHECK (attempt_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
