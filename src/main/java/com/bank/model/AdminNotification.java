package com.bank.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "admin_notification")
public class AdminNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "request_id")
    private Long requestId;

    @Column(name = "account_number", length = 20)
    private String accountNumber;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AdminNotification() {}

    public AdminNotification(String title, String message, String category,
                             Long customerId, Long requestId, String accountNumber) {
        this.title = title;
        this.message = message;
        this.category = category;
        this.customerId = customerId;
        this.requestId = requestId;
        this.accountNumber = accountNumber;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getCategory() { return category; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public Long getCustomerId() { return customerId; }
    public Long getRequestId() { return requestId; }
    public String getAccountNumber() { return accountNumber; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
