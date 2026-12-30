package com.bank.dto;

import java.math.BigDecimal;
import java.util.List;

public record PagedTransactionsDTO(
        List<TransactionDTO> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        BigDecimal totalCredits,
        BigDecimal totalDebits
) {
}
