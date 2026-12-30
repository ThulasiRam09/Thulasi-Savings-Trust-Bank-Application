package com.bank.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CustomerSessionDTO(
        Long id,
        String fullName,
        String email,
        String mobile,
        String role,
        String status,
        LocalDateTime createdAt,
        LocalDateTime lastLoginAt,
        boolean hasProfilePhoto,
        List<AccountDTO> accounts
) {
}
