-- Thulasi Savings & Trust Bank V3 Upgrade Migration (MySQL 8+)
-- Safe, non-destructive migration preserving all existing records.
-- Back up the database before executing.

ALTER TABLE bank_user
    MODIFY COLUMN balance DECIMAL(15,2) NOT NULL DEFAULT 0.00;

ALTER TABLE transaction_history
    MODIFY COLUMN transaction_id VARCHAR(50) NOT NULL,
    MODIFY COLUMN amount DECIMAL(15,2) NOT NULL,
    MODIFY COLUMN balance_after DECIMAL(15,2) NOT NULL;

CREATE TABLE IF NOT EXISTS bank_settings (
    id                                  BIGINT PRIMARY KEY,
    bank_name                           VARCHAR(100)  NOT NULL DEFAULT 'Thulasi Savings & Trust Bank',
    tagline                             VARCHAR(160)  NOT NULL DEFAULT 'Digital Banking Simulation',
    operational_notice                  VARCHAR(500),
    supported_account_types             VARCHAR(100)  NOT NULL DEFAULT 'SAVINGS,CURRENT,SALARY',
    savings_min_balance                 DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    current_min_balance                 DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    salary_min_balance                  DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    max_deposit_amount                  DECIMAL(15,2) NOT NULL DEFAULT 99999.99,
    max_withdrawal_amount               DECIMAL(15,2) NOT NULL DEFAULT 99999.99,
    max_transfer_amount                 DECIMAL(15,2) NOT NULL DEFAULT 99999.99,
    daily_withdrawal_limit              DECIMAL(15,2) NOT NULL DEFAULT 200000.00,
    daily_transfer_limit                DECIMAL(15,2) NOT NULL DEFAULT 250000.00,
    require_admin_approval_for_accounts BOOLEAN       NOT NULL DEFAULT TRUE,
    updated_at                          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by                          BIGINT        NULL
);

CREATE TABLE IF NOT EXISTS account_policy (
    account_number          VARCHAR(20)   NOT NULL PRIMARY KEY,
    opened_at               TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    min_balance_override    DECIMAL(15,2) NULL,
    daily_withdrawal_limit  DECIMAL(15,2) NULL,
    daily_transfer_limit    DECIMAL(15,2) NULL,
    updated_at              TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_account_policy_account
        FOREIGN KEY (account_number) REFERENCES bank_user (account_number)
);

CREATE TABLE IF NOT EXISTS password_reset_token (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT      NOT NULL,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMP   NOT NULL,
    used_at     TIMESTAMP   NULL,
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reset_token_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id),
    INDEX idx_reset_token_customer (customer_id, created_at)
);

CREATE TABLE IF NOT EXISTS customer_notification (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id     BIGINT       NOT NULL,
    title           VARCHAR(120) NOT NULL,
    message         VARCHAR(500) NOT NULL,
    category        VARCHAR(40)  NOT NULL,
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    reference_id    VARCHAR(64)  NULL,
    account_number  VARCHAR(20)  NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_customer_notif_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id),
    INDEX idx_customer_notif_read_date (customer_id, is_read, created_at)
);

-- Seed default settings row if missing
INSERT IGNORE INTO bank_settings (id, bank_name, tagline, supported_account_types)
VALUES (1, 'Thulasi Savings & Trust Bank', 'Digital Banking Simulation', 'SAVINGS,CURRENT,SALARY');

-- Backfill account_policy for existing bank_user rows
INSERT IGNORE INTO account_policy (account_number, opened_at)
SELECT account_number, CURRENT_TIMESTAMP FROM bank_user;

-- Add helpful query indexes idempotently using dynamic SQL
SET @idx1 = (SELECT COUNT(*) FROM information_schema.statistics
             WHERE table_schema = DATABASE() AND table_name = 'transaction_history' AND index_name = 'idx_transaction_date');
SET @sql1 = IF(@idx1 = 0, 'CREATE INDEX idx_transaction_date ON transaction_history (transaction_date)', 'SELECT 1');
PREPARE stmt1 FROM @sql1; EXECUTE stmt1; DEALLOCATE PREPARE stmt1;

SET @idx2 = (SELECT COUNT(*) FROM information_schema.statistics
             WHERE table_schema = DATABASE() AND table_name = 'transaction_history' AND index_name = 'idx_transaction_type_date');
SET @sql2 = IF(@idx2 = 0, 'CREATE INDEX idx_transaction_type_date ON transaction_history (transaction_type, transaction_date)', 'SELECT 1');
PREPARE stmt2 FROM @sql2; EXECUTE stmt2; DEALLOCATE PREPARE stmt2;

SET @idx3 = (SELECT COUNT(*) FROM information_schema.statistics
             WHERE table_schema = DATABASE() AND table_name = 'customer_identity' AND index_name = 'idx_customer_mobile');
SET @sql3 = IF(@idx3 = 0, 'CREATE INDEX idx_customer_mobile ON customer_identity (mobile)', 'SELECT 1');
PREPARE stmt3 FROM @sql3; EXECUTE stmt3; DEALLOCATE PREPARE stmt3;
