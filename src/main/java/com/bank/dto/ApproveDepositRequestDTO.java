package com.bank.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApproveDepositRequestDTO(
        @AssertTrue(message = "Confirm that the funds have been independently verified")
        boolean fundsVerified,
        @NotBlank(message = "A verification note is required")
        @Size(max = 255, message = "Verification note must be 255 characters or fewer")
        String reason
) {
}
