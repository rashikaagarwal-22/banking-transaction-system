CREATE TABLE IF NOT EXISTS failed_transaction (
    failed_id BIGSERIAL PRIMARY KEY,
    transaction_id VARCHAR(50) NOT NULL,
    operation VARCHAR(20),
    error_category VARCHAR(50) NOT NULL,
    reason VARCHAR(255),
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_failed_transaction_error_category ON failed_transaction(error_category);
