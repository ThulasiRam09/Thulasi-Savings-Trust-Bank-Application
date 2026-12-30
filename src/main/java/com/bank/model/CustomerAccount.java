package com.bank.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "customer_account")
public class CustomerAccount {

    @Id
    @Column(name = "account_number", nullable = false, length = 20)
    private String accountNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerIdentity customer;

    @Column(name = "linked_at", nullable = false)
    private LocalDateTime linkedAt;

    protected CustomerAccount() {
    }

    public CustomerAccount(String accountNumber, CustomerIdentity customer) {
        this.accountNumber = accountNumber;
        this.customer = customer;
    }

    @PrePersist
    void setLinkedAt() {
        if (linkedAt == null) {
            linkedAt = LocalDateTime.now();
        }
    }

    public String getAccountNumber() { return accountNumber; }
    public CustomerIdentity getCustomer() { return customer; }
    public LocalDateTime getLinkedAt() { return linkedAt; }
}
