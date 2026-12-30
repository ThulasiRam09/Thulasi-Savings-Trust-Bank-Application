package com.bank.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "deposit_request")
public class DepositRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerIdentity customer;

    @Column(name = "account_number", nullable = false, length = 20)
    private String accountNumber;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "bank_reference", length = 100)
    private String bankReference;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "review_note", length = 255)
    private String reviewNote;

    protected DepositRequest() {
    }

    public DepositRequest(CustomerIdentity customer, String accountNumber,
                          BigDecimal amount, String bankReference) {
        this.customer = customer;
        this.accountNumber = accountNumber;
        this.amount = amount;
        this.bankReference = bankReference;
        this.status = "PENDING";
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public void approve(Long adminId, String verificationNote) {
        this.status = "APPROVED";
        this.reviewedBy = adminId;
        this.reviewedAt = LocalDateTime.now();
        this.reviewNote = verificationNote;
    }

    public void reject(Long adminId, String reason) {
        this.status = "REJECTED";
        this.reviewedBy = adminId;
        this.reviewedAt = LocalDateTime.now();
        this.reviewNote = reason;
    }

    public Long getId() { return id; }
    public CustomerIdentity getCustomer() { return customer; }
    public String getAccountNumber() { return accountNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getBankReference() { return bankReference; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public Long getReviewedBy() { return reviewedBy; }
    public String getReviewNote() { return reviewNote; }
}
