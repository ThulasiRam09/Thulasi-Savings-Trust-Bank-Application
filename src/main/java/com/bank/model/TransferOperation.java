package com.bank.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transfer_operation")
public class TransferOperation {

    @Id
    @Column(name = "idempotency_key", length = 64)
    private String idempotencyKey;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "sender_account_number", nullable = false, length = 20)
    private String senderAccountNumber;

    @Column(name = "receiver_account_number", nullable = false, length = 20)
    private String receiverAccountNumber;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "outgoing_transaction_id", nullable = false, length = 50)
    private String outgoingTransactionId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected TransferOperation() {
    }

    public TransferOperation(String idempotencyKey, Long customerId, String senderAccountNumber,
                             String receiverAccountNumber, BigDecimal amount,
                             String outgoingTransactionId) {
        this.idempotencyKey = idempotencyKey;
        this.customerId = customerId;
        this.senderAccountNumber = senderAccountNumber;
        this.receiverAccountNumber = receiverAccountNumber;
        this.amount = amount;
        this.outgoingTransactionId = outgoingTransactionId;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public String getIdempotencyKey() { return idempotencyKey; }
    public Long getCustomerId() { return customerId; }
    public String getSenderAccountNumber() { return senderAccountNumber; }
    public String getReceiverAccountNumber() { return receiverAccountNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getOutgoingTransactionId() { return outgoingTransactionId; }
}
