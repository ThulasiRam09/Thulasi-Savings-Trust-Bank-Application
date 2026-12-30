package com.bank.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "customer_notification")
public class CustomerNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "reference_id", length = 64)
    private String referenceId;

    @Column(name = "account_number", length = 20)
    private String accountNumber;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected CustomerNotification() {
    }

    public CustomerNotification(Long customerId, String title, String message,
                                String category, String referenceId, String accountNumber) {
        this.customerId = customerId;
        this.title = title;
        this.message = message;
        this.category = category;
        this.referenceId = referenceId;
        this.accountNumber = accountNumber;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getCategory() { return category; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public String getReferenceId() { return referenceId; }
    public String getAccountNumber() { return accountNumber; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
