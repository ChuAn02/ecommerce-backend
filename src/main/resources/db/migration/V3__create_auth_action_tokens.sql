CREATE TABLE auth_action_tokens (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    action VARCHAR(30) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    consumed_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_auth_action_tokens PRIMARY KEY (id),
    CONSTRAINT uk_auth_action_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_auth_action_tokens_user FOREIGN KEY (user_id) REFERENCES auth_users (id) ON DELETE CASCADE,
    INDEX ix_auth_action_tokens_user_action (user_id, action),
    INDEX ix_auth_action_tokens_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
