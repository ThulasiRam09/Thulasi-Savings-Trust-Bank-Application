package com.bank.dto;

import java.time.LocalDateTime;

public record BeneficiaryDTO(
        Long id,
        String name,
        String accountNumber,
        String bankName,
        String ifscCode,
        LocalDateTime createdAt
) {
}
