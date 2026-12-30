package com.bank.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ApproveAccountRequestDTO(
        @AssertTrue(message = "Confirm that any opening funds have been received and verified")
        boolean fundsVerified,
        @Digits(integer = 13, fraction = 2,
                message = "Opening deposit can have up to two decimal places")
        BigDecimal openingDeposit,
        @Size(max = 255, message = "Review note must be 255 characters or fewer")
        String reason
) {
}
