CREATE TABLE archive_documents (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reference VARCHAR(40) NOT NULL,
    title VARCHAR(255) NOT NULL,
    filing_type VARCHAR(100) NOT NULL,
    academic_year VARCHAR(30) NOT NULL,
    location VARCHAR(30) NOT NULL DEFAULT 'OBK1-015',
    state ENUM('STORED', 'RETRIEVED', 'DISPOSED') NOT NULL,
    storage_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_archive_reference UNIQUE (reference),
    INDEX idx_archive_state_storage (state, storage_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE archive_document_movements (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT NOT NULL,
    request_id BIGINT NOT NULL,
    action ENUM('IN', 'OUT', 'RETURNED', 'DISPOSAL') NOT NULL,
    actor_id BIGINT NOT NULL,
    occurred_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_archive_movement_request UNIQUE (request_id),
    CONSTRAINT fk_archive_movement_document FOREIGN KEY (document_id) REFERENCES archive_documents(id),
    CONSTRAINT fk_archive_movement_request FOREIGN KEY (request_id) REFERENCES service_requests(id),
    CONSTRAINT fk_archive_movement_actor FOREIGN KEY (actor_id) REFERENCES users(id),
    INDEX idx_archive_movement_time (occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
