package com.bank.dto;

public class BankSummaryDTO {

    private int totalAccounts;
    private int activeAccounts;
    private int closedAccounts;
    private double totalBalance;

    public BankSummaryDTO() {
    }

    public BankSummaryDTO(int totalAccounts, int activeAccounts, int closedAccounts, double totalBalance) {
        this.totalAccounts = totalAccounts;
        this.activeAccounts = activeAccounts;
        this.closedAccounts = closedAccounts;
        this.totalBalance = totalBalance;
    }

    public int getTotalAccounts() {
        return totalAccounts;
    }

    public void setTotalAccounts(int totalAccounts) {
        this.totalAccounts = totalAccounts;
    }

    public int getActiveAccounts() {
        return activeAccounts;
    }

    public void setActiveAccounts(int activeAccounts) {
        this.activeAccounts = activeAccounts;
    }

    public int getClosedAccounts() {
        return closedAccounts;
    }

    public void setClosedAccounts(int closedAccounts) {
        this.closedAccounts = closedAccounts;
    }

    public double getTotalBalance() {
        return totalBalance;
    }

    public void setTotalBalance(double totalBalance) {
        this.totalBalance = totalBalance;
    }
}
