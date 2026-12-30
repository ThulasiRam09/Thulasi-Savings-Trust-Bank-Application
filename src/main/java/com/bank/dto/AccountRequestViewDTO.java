package com.bank.dto;

import java.time.LocalDateTime;

public record AccountRequestViewDTO(
        Long id,
        Long customerId,
        String customerName,
        String customerEmail,
        String requestType,
        String accountType,
        String accountNumber,
        String requestedStatus,
        String reason,
        String status,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt,
        Long reviewedBy,
        String reviewNote
) {
}
