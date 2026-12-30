package com.bank.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminAccountDTO(
        String accountNumber,
        String accountType,
        BigDecimal balance,
        String status,
        Long ownerId,
        String ownerName,
        String ownerEmail,
        LocalDateTime openedAt,
        BigDecimal effectiveMinBalance,
        BigDecimal effectiveDailyWithdrawalLimit,
        BigDecimal effectiveDailyTransferLimit,
        BigDecimal minBalanceOverride,
        BigDecimal dailyWithdrawalLimitOverride,
        BigDecimal dailyTransferLimitOverride
) {
}
