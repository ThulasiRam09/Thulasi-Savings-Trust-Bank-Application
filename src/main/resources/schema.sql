-- Bank schema. Spring runs this script to create missing tables.
-- Existing tables are not modified; use a migration for schema changes.

CREATE TABLE IF NOT EXISTS bank_user (
    user_id         INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    mobile          VARCHAR(15)  NOT NULL,
    email           VARCHAR(100),
    address         VARCHAR(255),
    account_number  VARCHAR(20)  NOT NULL UNIQUE,
    account_type    VARCHAR(20)  NOT NULL,
    balance         DECIMAL(15,2) NOT NULL DEFAULT 0,
    pin             VARCHAR(10)  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS transaction_history (
    transaction_id   VARCHAR(50)  NOT NULL,
    account_number   VARCHAR(20)  NOT NULL,
    transaction_type VARCHAR(30)  NOT NULL,
    amount           DECIMAL(15,2) NOT NULL,
    balance_after    DECIMAL(15,2) NOT NULL,
    description      VARCHAR(255),
    remarks          VARCHAR(255),
    transaction_date TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (transaction_id),
    INDEX idx_account (account_number),
    CONSTRAINT fk_transaction_account
        FOREIGN KEY (account_number) REFERENCES bank_user (account_number)
);

CREATE TABLE IF NOT EXISTS customer_identity (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(254) NOT NULL UNIQUE,
    mobile          VARCHAR(10)  NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER',
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_at   TIMESTAMP    NULL,
    INDEX idx_customer_status (status),
    INDEX idx_customer_created (created_at)
);

CREATE TABLE IF NOT EXISTS customer_profile_photo (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id     BIGINT       NOT NULL UNIQUE,
    content_type    VARCHAR(20)  NOT NULL,
    image_data      MEDIUMBLOB   NOT NULL,
    CONSTRAINT fk_profile_photo_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id)
);

CREATE TABLE IF NOT EXISTS customer_account (
    account_number  VARCHAR(20) NOT NULL PRIMARY KEY,
    customer_id     BIGINT      NOT NULL,
    linked_at       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_customer_account_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id),
    CONSTRAINT fk_customer_account_bank_user
        FOREIGN KEY (account_number) REFERENCES bank_user (account_number),
    INDEX idx_customer_account_owner (customer_id)
);

CREATE TABLE IF NOT EXISTS customer_beneficiary (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id     BIGINT       NOT NULL,
    name            VARCHAR(100) NOT NULL,
    account_number  VARCHAR(20)  NOT NULL,
    bank_name       VARCHAR(100) NOT NULL,
    ifsc_code       VARCHAR(11)  NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_beneficiary_owner_account UNIQUE (customer_id, account_number),
    CONSTRAINT fk_beneficiary_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id),
    INDEX idx_beneficiary_owner (customer_id)
);

CREATE TABLE IF NOT EXISTS transfer_operation (
    idempotency_key         VARCHAR(64)  NOT NULL PRIMARY KEY,
    customer_id             BIGINT       NOT NULL,
    sender_account_number   VARCHAR(20)  NOT NULL,
    receiver_account_number VARCHAR(20)  NOT NULL,
    amount                  DECIMAL(15,2) NOT NULL,
    outgoing_transaction_id VARCHAR(50)  NOT NULL,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_transfer_operation_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id),
    CONSTRAINT fk_transfer_operation_transaction
        FOREIGN KEY (outgoing_transaction_id) REFERENCES transaction_history (transaction_id)
);

CREATE TABLE IF NOT EXISTS financial_operation (
    idempotency_key VARCHAR(64) NOT NULL PRIMARY KEY,
    customer_id     BIGINT NOT NULL,
    operation_type  VARCHAR(20) NOT NULL,
    account_number  VARCHAR(20) NOT NULL,
    amount          DECIMAL(15,2) NOT NULL,
    transaction_id  VARCHAR(50) NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_financial_operation_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id),
    CONSTRAINT fk_financial_operation_account
        FOREIGN KEY (account_number) REFERENCES bank_user (account_number),
    CONSTRAINT fk_financial_operation_transaction
        FOREIGN KEY (transaction_id) REFERENCES transaction_history (transaction_id)
);

CREATE TABLE IF NOT EXISTS security_event (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_type      VARCHAR(40)  NOT NULL,
    email           VARCHAR(254),
    actor_user_id   BIGINT,
    client_ip       VARCHAR(64),
    details         VARCHAR(255),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_security_event_type_date (event_type, created_at),
    INDEX idx_security_event_email_date (email, created_at)
);

CREATE TABLE IF NOT EXISTS admin_audit_log (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_user_id   BIGINT       NOT NULL,
    target_user_id  BIGINT,
    action          VARCHAR(60)  NOT NULL,
    details         VARCHAR(255),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_admin_audit_actor
        FOREIGN KEY (admin_user_id) REFERENCES customer_identity (id),
    INDEX idx_admin_audit_date (created_at)
);

CREATE TABLE IF NOT EXISTS deposit_request (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id     BIGINT       NOT NULL,
    account_number  VARCHAR(20)  NOT NULL,
    amount          DECIMAL(15,2) NOT NULL,
    bank_reference  VARCHAR(100),
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at     TIMESTAMP    NULL,
    reviewed_by     BIGINT,
    review_note     VARCHAR(255),
    CONSTRAINT fk_deposit_request_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id),
    CONSTRAINT fk_deposit_request_account
        FOREIGN KEY (account_number) REFERENCES bank_user (account_number),
    CONSTRAINT fk_deposit_request_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES customer_identity (id),
    INDEX idx_deposit_request_status_date (status, created_at),
    INDEX idx_deposit_request_customer_date (customer_id, created_at)
);

CREATE TABLE IF NOT EXISTS admin_notification (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    title           VARCHAR(120) NOT NULL,
    message         VARCHAR(500) NOT NULL,
    category        VARCHAR(40)  NOT NULL,
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    customer_id     BIGINT,
    request_id      BIGINT,
    account_number  VARCHAR(20),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_admin_notification_read_date (is_read, created_at)
);

CREATE TABLE IF NOT EXISTS account_request (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id     BIGINT       NOT NULL,
    request_type    VARCHAR(30)  NOT NULL,
    account_type    VARCHAR(20),
    account_number  VARCHAR(20),
    requested_status VARCHAR(20),
    reason          VARCHAR(255),
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at     TIMESTAMP    NULL,
    reviewed_by     BIGINT,
    review_note     VARCHAR(255),
    CONSTRAINT fk_account_request_customer
        FOREIGN KEY (customer_id) REFERENCES customer_identity (id),
    CONSTRAINT fk_account_request_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES customer_identity (id),
    CONSTRAINT fk_account_request_account
        FOREIGN KEY (account_number) REFERENCES bank_user (account_number),
    INDEX idx_account_request_status_date (status, created_at),
    INDEX idx_account_request_customer_date (customer_id, created_at)
);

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
