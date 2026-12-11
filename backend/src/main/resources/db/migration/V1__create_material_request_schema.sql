CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(254) COLLATE utf8mb4_bin NOT NULL,
    password_hash VARCHAR(60) NOT NULL,
    role ENUM('TEACHER', 'ADMIN') NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    admin_slot TINYINT GENERATED ALWAYS AS (CASE WHEN role = 'ADMIN' THEN 1 END) VIRTUAL,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_admin_slot UNIQUE (admin_slot),
    CONSTRAINT chk_users_email_lowercase CHECK (email = LOWER(email)),
    CONSTRAINT chk_users_failed_attempts CHECK (failed_login_attempts >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE materials (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    unit VARCHAR(100) NOT NULL,
    stock_quantity INT NOT NULL,
    low_stock_threshold INT NOT NULL DEFAULT 5,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_materials_name UNIQUE (name),
    CONSTRAINT chk_materials_stock CHECK (stock_quantity >= 0),
    CONSTRAINT chk_materials_threshold CHECK (low_stock_threshold >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE material_requests (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    requester_id BIGINT NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    rejection_reason VARCHAR(500) NULL,
    decided_by BIGINT NULL,
    decided_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    INDEX idx_requests_status_created_at (status, created_at),
    INDEX idx_requests_requester_id (requester_id),
    CONSTRAINT fk_requests_requester FOREIGN KEY (requester_id) REFERENCES users (id),
    CONSTRAINT fk_requests_decider FOREIGN KEY (decided_by) REFERENCES users (id),
    CONSTRAINT chk_requests_decision CHECK (
        (status = 'PENDING' AND decided_at IS NULL AND rejection_reason IS NULL)
        OR (status = 'APPROVED' AND decided_at IS NOT NULL AND rejection_reason IS NULL)
        OR (status = 'REJECTED' AND decided_at IS NOT NULL AND rejection_reason IS NOT NULL
            AND CHAR_LENGTH(TRIM(rejection_reason)) BETWEEN 5 AND 500)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE material_request_items (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    material_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    material_name VARCHAR(255) NOT NULL,
    unit VARCHAR(100) NOT NULL,
    CONSTRAINT uq_request_items_material UNIQUE (request_id, material_id),
    CONSTRAINT fk_request_items_request FOREIGN KEY (request_id) REFERENCES material_requests (id),
    CONSTRAINT fk_request_items_material FOREIGN KEY (material_id) REFERENCES materials (id),
    CONSTRAINT chk_request_items_quantity CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE stock_movements (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    material_id BIGINT NOT NULL,
    movement_type ENUM('INITIAL', 'RESTOCK', 'ADJUSTMENT', 'REQUEST_APPROVED') NOT NULL,
    quantity_change INT NOT NULL,
    quantity_before INT NOT NULL,
    quantity_after INT NOT NULL,
    reason VARCHAR(500) NULL,
    request_item_id BIGINT NULL,
    performed_by BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_stock_movements_material_created_at (material_id, created_at),
    CONSTRAINT uq_stock_movements_request_item UNIQUE (request_item_id),
    CONSTRAINT fk_stock_movements_material FOREIGN KEY (material_id) REFERENCES materials (id),
    CONSTRAINT fk_stock_movements_request_item FOREIGN KEY (request_item_id) REFERENCES material_request_items (id),
    CONSTRAINT fk_stock_movements_performer FOREIGN KEY (performed_by) REFERENCES users (id),
    CONSTRAINT chk_stock_movements_quantity CHECK (
        quantity_before >= 0 AND quantity_after >= 0 AND quantity_change <> 0
        AND quantity_after - quantity_before = quantity_change
    ),
    CONSTRAINT chk_stock_movements_adjustment_reason CHECK (
        movement_type <> 'ADJUSTMENT' OR (reason IS NOT NULL AND CHAR_LENGTH(TRIM(reason)) > 0)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE email_notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    notification_type ENUM('APPROVED', 'REJECTED') NOT NULL,
    recipient_email VARCHAR(254) NOT NULL,
    status ENUM('PENDING', 'SENT', 'FAILED') NOT NULL DEFAULT 'PENDING',
    attempt_count INT NOT NULL DEFAULT 0,
    last_error VARCHAR(500) NULL,
    sent_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_email_notifications_request_type UNIQUE (request_id, notification_type),
    CONSTRAINT fk_email_notifications_request FOREIGN KEY (request_id) REFERENCES material_requests (id),
    CONSTRAINT chk_email_notifications_attempt_count CHECK (attempt_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
