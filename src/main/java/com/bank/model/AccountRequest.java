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

import java.time.LocalDateTime;

@Entity
@Table(name = "account_request")
public class AccountRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerIdentity customer;

    @Column(name = "request_type", nullable = false, length = 30)
    private String requestType;

    @Column(name = "account_type", length = 20)
    private String accountType;

    @Column(name = "account_number", length = 20)
    private String accountNumber;

    @Column(name = "requested_status", length = 20)
    private String requestedStatus;

    @Column(length = 255)
    private String reason;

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

    protected AccountRequest() {
    }

    private AccountRequest(CustomerIdentity customer, String requestType,
                           String accountType, String accountNumber,
                           String requestedStatus, String reason) {
        this.customer = customer;
        this.requestType = requestType;
        this.accountType = accountType;
        this.accountNumber = accountNumber;
        this.requestedStatus = requestedStatus;
        this.reason = reason;
    }

    public static AccountRequest open(CustomerIdentity customer, String accountType, String reason) {
        return new AccountRequest(customer, "OPEN_ACCOUNT", accountType, null, null, reason);
    }

    public static AccountRequest changeStatus(CustomerIdentity customer, String accountNumber,
                                              String requestedStatus, String reason) {
        return new AccountRequest(customer, "STATUS_CHANGE", null, accountNumber,
                requestedStatus, reason);
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public void approve(Long adminId, String note, String approvedAccountNumber) {
        this.status = "APPROVED";
        this.reviewedBy = adminId;
        this.reviewedAt = LocalDateTime.now();
        this.reviewNote = note;
        if (approvedAccountNumber != null) {
            this.accountNumber = approvedAccountNumber;
        }
    }

    public void cancel() {
        if (!"PENDING".equals(this.status)) {
            throw new IllegalArgumentException("Only pending requests can be cancelled");
        }
        this.status = "CANCELLED";
        this.reviewedAt = LocalDateTime.now();
    }

    public void reject(Long adminId, String note) {
        this.status = "REJECTED";
        this.reviewedBy = adminId;
        this.reviewedAt = LocalDateTime.now();
        this.reviewNote = note;
    }

    public Long getId() { return id; }
    public CustomerIdentity getCustomer() { return customer; }
    public String getRequestType() { return requestType; }
    public String getAccountType() { return accountType; }
    public String getAccountNumber() { return accountNumber; }
    public String getRequestedStatus() { return requestedStatus; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public Long getReviewedBy() { return reviewedBy; }
    public String getReviewNote() { return reviewNote; }
}
