package com.bank.service;

import com.bank.dto.AccountDTO;
import com.bank.dto.BankSummaryDTO;
import com.bank.dto.DepositRequestDTO;
import com.bank.dto.WithdrawRequestDTO;

import java.util.List;

public interface AccountService {

    AccountDTO createAccount(AccountDTO accountDTO);

    AccountDTO getAccountByNumber(String accountNumber);

    AccountDTO checkBalance(String accountNumber);

    List<AccountDTO> getAllAccounts();

    AccountDTO deposit(Long customerId, String idempotencyKey, DepositRequestDTO depositRequest);

    AccountDTO withdraw(Long customerId, String idempotencyKey, WithdrawRequestDTO withdrawRequest);

    AccountDTO updateCustomer(String accountNumber, String name, String mobile);

    void closeAccount(String accountNumber);

    BankSummaryDTO bankSummary();
}
