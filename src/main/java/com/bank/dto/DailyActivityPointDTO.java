package com.bank.dto;

import java.math.BigDecimal;

public record DailyActivityPointDTO(
        String date,
        BigDecimal deposits,
        BigDecimal withdrawals,
        BigDecimal transfers,
        long count
) {
}
