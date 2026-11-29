ALTER TABLE transaction_audit ADD COLUMN IF NOT EXISTS operation VARCHAR(20);
ALTER TABLE transaction_audit ADD COLUMN IF NOT EXISTS account_id BIGINT;
