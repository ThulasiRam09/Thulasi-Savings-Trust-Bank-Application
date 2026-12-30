package com.bank.dto;

import java.math.BigDecimal;

public record TransactionReceiptDTO(
        String transactionId,
        String accountNumber,
        String maskedAccountNumber,
        String accountHolderName,
        String accountType,
        String transactionType,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String transactionDate,
        String description,
        String status,
        String bankName,
        String simulationNotice
) {
}
