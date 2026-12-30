package com.bank.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BankSettingsDTO(
        @NotBlank(message = "Bank display name is required")
        @Size(max = 100, message = "Bank name must be at most 100 characters")
        String bankName,
        @NotBlank(message = "Tagline is required")
        @Size(max = 160, message = "Tagline must be at most 160 characters")
        String tagline,
        @Size(max = 500, message = "Operational notice must be at most 500 characters")
        String operationalNotice,
        @NotEmpty(message = "At least one account type must be enabled")
        List<String> supportedAccountTypes,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal savingsMinBalance,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal currentMinBalance,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal salaryMinBalance,
        @NotNull @DecimalMin("1.00") @Digits(integer = 7, fraction = 2)
        BigDecimal maxDepositAmount,
        @NotNull @DecimalMin("1.00") @Digits(integer = 7, fraction = 2)
        BigDecimal maxWithdrawalAmount,
        @NotNull @DecimalMin("1.00") @Digits(integer = 7, fraction = 2)
        BigDecimal maxTransferAmount,
        @NotNull @DecimalMin("1.00") @Digits(integer = 10, fraction = 2)
        BigDecimal dailyWithdrawalLimit,
        @NotNull @DecimalMin("1.00") @Digits(integer = 10, fraction = 2)
        BigDecimal dailyTransferLimit,
        boolean requireAdminApprovalForAccounts,
        LocalDateTime updatedAt,
        Long updatedBy
) {
}
