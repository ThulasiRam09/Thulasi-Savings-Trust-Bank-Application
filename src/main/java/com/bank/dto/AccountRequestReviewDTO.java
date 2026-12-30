package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccountRequestReviewDTO(
        @NotBlank(message = "Review note is required")
        @Size(max = 255, message = "Review note must be 255 characters or fewer")
        String reason
) {
}
