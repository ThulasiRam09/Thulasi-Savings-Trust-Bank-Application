package com.bank.dto;

import java.time.LocalDateTime;

public record SecurityEventDTO(
        Long id,
        String eventType,
        String email,
        Long actorUserId,
        String clientIp,
        String details,
        LocalDateTime createdAt
) {
}
