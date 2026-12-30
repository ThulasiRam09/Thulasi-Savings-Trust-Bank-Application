package com.bank.dto;

import java.util.List;

public record AdminUserDetailDTO(
        AdminUserDTO user,
        List<AccountDTO> accounts,
        List<TransactionDTO> transactions
) {
}
