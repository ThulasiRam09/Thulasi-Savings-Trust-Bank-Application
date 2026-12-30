package com.bank.dto;

import java.time.LocalDateTime;

public record AdminAuditDTO(
        Long id,
        Long adminUserId,
        String adminName,
        String adminEmail,
        Long targetUserId,
        String targetName,
        String targetEmail,
        String action,
        String details,
        LocalDateTime createdAt
) {
}
