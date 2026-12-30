package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AccountStatusRequestDTO(
        @NotBlank(message = "Requested status is required")
        @Pattern(regexp = "^(ACTIVE|FROZEN|INACTIVE|DISABLED)$",
                message = "Status must be ACTIVE, FROZEN, or INACTIVE")
        String requestedStatus,
        @Size(max = 255, message = "Note must be 255 characters or fewer")
        String reason
) {
}
