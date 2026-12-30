package com.bank.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record LedgerAdjustmentRequestDTO(
        @NotBlank(message = "Adjustment direction is required")
        @Pattern(regexp = "^(CREDIT|DEBIT)$", message = "Direction must be CREDIT or DEBIT")
        String direction,
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than ₹0.00")
        @DecimalMax(value = "999999.99", message = "Amount exceeds single adjustment limit")
        @Digits(integer = 6, fraction = 2, message = "Amount can have at most two decimal places")
        BigDecimal amount,
        @NotBlank(message = "A detailed reason is required for ledger adjustments")
        @Size(min = 5, max = 220, message = "Reason must be between 5 and 220 characters")
        String reason
) {
}
