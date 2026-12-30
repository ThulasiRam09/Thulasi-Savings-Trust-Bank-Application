package com.bank.dto;

import java.math.BigDecimal;
import java.util.List;

public record PublicBankSettingsDTO(
        String bankName,
        String tagline,
        String operationalNotice,
        List<String> supportedAccountTypes,
        BigDecimal savingsMinBalance,
        BigDecimal currentMinBalance,
        BigDecimal salaryMinBalance,
        BigDecimal maxDepositAmount,
        BigDecimal maxWithdrawalAmount,
        BigDecimal maxTransferAmount,
        BigDecimal dailyWithdrawalLimit,
        BigDecimal dailyTransferLimit,
        boolean requireAdminApprovalForAccounts
) {
}
