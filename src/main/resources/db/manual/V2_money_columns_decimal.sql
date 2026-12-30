-- Apply once to an existing MySQL database before deploying the BigDecimal model.
ALTER TABLE bank_user
    MODIFY COLUMN balance DECIMAL(15,2) NOT NULL DEFAULT 0.00;

ALTER TABLE transaction_history
    MODIFY COLUMN amount DECIMAL(15,2) NOT NULL,
    MODIFY COLUMN balance_after DECIMAL(15,2) NOT NULL;
