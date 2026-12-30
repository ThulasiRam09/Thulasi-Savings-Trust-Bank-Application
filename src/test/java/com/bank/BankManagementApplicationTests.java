package com.bank;

import com.bank.model.BankUser;
import com.bank.model.Transaction;
import com.bank.repository.AccountRepository;
import com.bank.repository.TransactionRepository;
import com.bank.util.TransactionIdGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class BankManagementApplicationTests {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void repositoriesCanReadExistingMySqlSchema() {
        assertNotNull(accountRepository.findAllByOrderByAccountNumberAsc());
        assertNotNull(accountRepository.getBankSummary());
        assertNotNull(transactionRepository.findAllByOrderByTransactionDateDescTransactionIdDesc());
    }

    @Test
    @Transactional
    void accountRepositoriesCanLockRowsForUpdates() {
        BankUser first = testAccount();
        BankUser second = testAccount();
        accountRepository.saveAll(List.of(first, second));

        assertNotNull(accountRepository.findByAccountNumberAndStatusForUpdate(
                first.getAccountNumber(), first.getStatus()).orElseThrow());

        List<BankUser> lockedAccounts = accountRepository.findByAccountNumbersForUpdate(
                List.of(first.getAccountNumber(), second.getAccountNumber()));
        assertEquals(2, lockedAccounts.size());
    }

    @Test
    @Transactional
    void repositoriesCanPersistAnAccountAndItsTransaction() {
        BankUser account = accountRepository.saveAndFlush(testAccount());
        Transaction transaction = new Transaction(
                TransactionIdGenerator.next(), "TEST", 1.0, 501.0, "Integration test");
        transaction.setAccountNumber(account.getAccountNumber());
        transaction.setTransactionDate(LocalDateTime.now());
        transactionRepository.saveAndFlush(transaction);

        List<Transaction> savedTransactions =
                transactionRepository.findByAccountNumberOrderByTransactionDateDescTransactionIdDesc(
                        account.getAccountNumber());
        assertEquals(1, savedTransactions.size());
        assertEquals(transaction.getTransactionId(),
                savedTransactions.get(0).getTransactionId());
    }

    private BankUser testAccount() {
        String accountNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        return new BankUser(
                "Test Account", "1234567890", "test@example.com", "Test Address",
                accountNumber, "SAVINGS", 500.0, "1234");
    }
}
