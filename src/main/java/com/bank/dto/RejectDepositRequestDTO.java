package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectDepositRequestDTO(
        @NotBlank(message = "A rejection reason is required")
        @Size(max = 255, message = "Rejection reason must be 255 characters or fewer")
        String reason
) {
}
