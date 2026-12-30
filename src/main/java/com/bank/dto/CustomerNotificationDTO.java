package com.bank.dto;

import java.time.LocalDateTime;

public record CustomerNotificationDTO(
        Long id,
        String title,
        String message,
        String category,
        boolean read,
        String referenceId,
        String accountNumber,
        LocalDateTime createdAt
) {
}
