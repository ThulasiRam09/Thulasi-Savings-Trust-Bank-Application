package com.bank.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateDepositRequestDTO(
        @NotBlank(message = "Choose an account")
        String accountNumber,
        @NotNull(message = "Enter an amount")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        @Digits(integer = 13, fraction = 2, message = "Amount can have up to two decimal places")
        BigDecimal amount,
        @Size(max = 100, message = "Bank reference must be 100 characters or fewer")
        String bankReference
) {
}
