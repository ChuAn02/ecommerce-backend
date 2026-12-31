CREATE TABLE api_idempotency_requests (
    actor_id CHAR(36) NOT NULL,
    operation VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    idempotency_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    claim_id CHAR(36) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    response_status SMALLINT NULL,
    response_body LONGTEXT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at TIMESTAMP(6) NULL,
    CONSTRAINT pk_api_idempotency_requests PRIMARY KEY (actor_id, operation, idempotency_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
