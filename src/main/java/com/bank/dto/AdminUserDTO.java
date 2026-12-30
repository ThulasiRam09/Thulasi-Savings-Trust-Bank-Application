package com.bank.dto;

import java.time.LocalDateTime;

public record AdminUserDTO(
        Long id,
        String fullName,
        String email,
        String mobile,
        String status,
        LocalDateTime createdAt,
        LocalDateTime lastLoginAt,
        long accountCount
) {
}
