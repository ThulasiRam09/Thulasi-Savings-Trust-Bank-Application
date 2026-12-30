package com.bank.dto;

public record RecipientLookupDTO(
        String accountNumber,
        String maskedAccountNumber,
        String maskedHolderName,
        String accountType,
        boolean ownAccount
) {
}
