package com.bank.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DepositRequestViewDTO(
        Long id,
        Long customerId,
        String customerName,
        String customerEmail,
        String accountNumber,
        BigDecimal amount,
        String bankReference,
        String status,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt,
        Long reviewedBy,
        String reviewNote
) {
}
