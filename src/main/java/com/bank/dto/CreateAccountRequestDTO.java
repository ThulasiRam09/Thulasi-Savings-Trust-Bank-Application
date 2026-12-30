package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateAccountRequestDTO(
        @NotBlank(message = "Account type is required")
        @Pattern(regexp = "^(SAVINGS|CURRENT|SALARY)$",
                message = "Account type must be SAVINGS, CURRENT, or SALARY")
        String accountType,
        @Size(max = 255, message = "Note must be 255 characters or fewer")
        String reason
) {
}
