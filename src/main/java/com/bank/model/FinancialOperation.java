package com.bank.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "financial_operation")
public class FinancialOperation {

    @Id
    @Column(name = "idempotency_key", nullable = false, length = 64)
    private String idempotencyKey;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "operation_type", nullable = false, length = 20)
    private String operationType;

    @Column(name = "account_number", nullable = false, length = 20)
    private String accountNumber;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "transaction_id", nullable = false, length = 50)
    private String transactionId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected FinancialOperation() {
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public FinancialOperation(String idempotencyKey, Long customerId, String operationType,
                              String accountNumber, BigDecimal amount, String transactionId) {
        this.idempotencyKey = idempotencyKey;
        this.customerId = customerId;
        this.operationType = operationType;
        this.accountNumber = accountNumber;
        this.amount = amount;
        this.transactionId = transactionId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getOperationType() {
        return operationType;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
