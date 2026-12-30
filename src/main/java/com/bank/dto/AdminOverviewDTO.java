package com.bank.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminOverviewDTO(
        long totalRegisteredUsers,
        long activeUsers,
        long inactiveUsers,
        long totalBankAccounts,
        long activeAccounts,
        long frozenAccounts,
        long closedAccounts,
        BigDecimal totalBankBalance,
        BigDecimal totalDeposits,
        BigDecimal totalWithdrawals,
        long totalTransactions,
        long pendingAccountRequests,
        BigDecimal depositsToday,
        BigDecimal withdrawalsToday,
        long transactionsToday,
        long dailyActiveUsers,
        long failedLoginsLast24Hours,
        List<AdminUserDTO> recentRegistrations,
        List<TransactionDTO> recentFinancialTransactions,
        BigDecimal totalTransferVolume,
        BigDecimal transfersToday,
        List<DailyActivityPointDTO> dailyActivity,
        List<TransactionDTO> recentTransactions,
        List<AdminAuditDTO> recentAuditEvents
) {
}
