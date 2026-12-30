package com.bank.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_settings")
public class BankSettings {

    public static final Long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Column(name = "bank_name", nullable = false, length = 100)
    private String bankName = "Thulasi Savings & Trust Bank";

    @Column(nullable = false, length = 160)
    private String tagline = "Digital Banking Simulation";

    @Column(name = "operational_notice", length = 500)
    private String operationalNotice;

    @Column(name = "supported_account_types", nullable = false, length = 100)
    private String supportedAccountTypes = "SAVINGS,CURRENT,SALARY";

    @Column(name = "savings_min_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal savingsMinBalance = BigDecimal.ZERO.setScale(2);

    @Column(name = "current_min_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal currentMinBalance = BigDecimal.ZERO.setScale(2);

    @Column(name = "salary_min_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal salaryMinBalance = BigDecimal.ZERO.setScale(2);

    @Column(name = "max_deposit_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal maxDepositAmount = new BigDecimal("99999.99");

    @Column(name = "max_withdrawal_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal maxWithdrawalAmount = new BigDecimal("99999.99");

    @Column(name = "max_transfer_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal maxTransferAmount = new BigDecimal("99999.99");

    @Column(name = "daily_withdrawal_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal dailyWithdrawalLimit = new BigDecimal("200000.00");

    @Column(name = "daily_transfer_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal dailyTransferLimit = new BigDecimal("250000.00");

    @Column(name = "require_admin_approval_for_accounts", nullable = false)
    private boolean requireAdminApprovalForAccounts = true;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by")
    private Long updatedBy;

    public BankSettings() {
    }

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getTagline() { return tagline; }
    public void setTagline(String tagline) { this.tagline = tagline; }

    public String getOperationalNotice() { return operationalNotice; }
    public void setOperationalNotice(String operationalNotice) { this.operationalNotice = operationalNotice; }

    public String getSupportedAccountTypes() { return supportedAccountTypes; }
    public void setSupportedAccountTypes(String supportedAccountTypes) { this.supportedAccountTypes = supportedAccountTypes; }

    public BigDecimal getSavingsMinBalance() { return savingsMinBalance; }
    public void setSavingsMinBalance(BigDecimal savingsMinBalance) { this.savingsMinBalance = savingsMinBalance; }

    public BigDecimal getCurrentMinBalance() { return currentMinBalance; }
    public void setCurrentMinBalance(BigDecimal currentMinBalance) { this.currentMinBalance = currentMinBalance; }

    public BigDecimal getSalaryMinBalance() { return salaryMinBalance; }
    public void setSalaryMinBalance(BigDecimal salaryMinBalance) { this.salaryMinBalance = salaryMinBalance; }

    public BigDecimal getMaxDepositAmount() { return maxDepositAmount; }
    public void setMaxDepositAmount(BigDecimal maxDepositAmount) { this.maxDepositAmount = maxDepositAmount; }

    public BigDecimal getMaxWithdrawalAmount() { return maxWithdrawalAmount; }
    public void setMaxWithdrawalAmount(BigDecimal maxWithdrawalAmount) { this.maxWithdrawalAmount = maxWithdrawalAmount; }

    public BigDecimal getMaxTransferAmount() { return maxTransferAmount; }
    public void setMaxTransferAmount(BigDecimal maxTransferAmount) { this.maxTransferAmount = maxTransferAmount; }

    public BigDecimal getDailyWithdrawalLimit() { return dailyWithdrawalLimit; }
    public void setDailyWithdrawalLimit(BigDecimal dailyWithdrawalLimit) { this.dailyWithdrawalLimit = dailyWithdrawalLimit; }

    public BigDecimal getDailyTransferLimit() { return dailyTransferLimit; }
    public void setDailyTransferLimit(BigDecimal dailyTransferLimit) { this.dailyTransferLimit = dailyTransferLimit; }

    public boolean isRequireAdminApprovalForAccounts() { return requireAdminApprovalForAccounts; }
    public void setRequireAdminApprovalForAccounts(boolean requireAdminApprovalForAccounts) {
        this.requireAdminApprovalForAccounts = requireAdminApprovalForAccounts;
    }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
}
