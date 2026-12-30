package com.bank.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AccountLimitsUpdateDTO(
        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal minBalanceOverride,
        @DecimalMin("1.00") @Digits(integer = 10, fraction = 2)
        BigDecimal dailyWithdrawalLimit,
        @DecimalMin("1.00") @Digits(integer = 10, fraction = 2)
        BigDecimal dailyTransferLimit,
        @NotBlank(message = "A reason is required for limit updates")
        @Size(min = 5, max = 255, message = "Reason must be between 5 and 255 characters")
        String reason
) {
}
