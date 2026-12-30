package com.bank.dto;

import java.time.LocalDateTime;

public record AdminNotificationDTO(
        Long id,
        String title,
        String message,
        String category,
        boolean read,
        Long customerId,
        Long requestId,
        String accountNumber,
        LocalDateTime createdAt
) {}
