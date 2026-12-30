package com.bank;

import com.bank.model.BankUser;
import com.bank.model.CustomerIdentity;
import com.bank.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OwnershipAndTransferIntegrationTests extends BankingIntegrationTestSupport {

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    void customerCannotReadAnotherCustomersAccountOrAdminData() throws Exception {
        CustomerIdentity owner = activeCustomer(uniqueEmail());
        CustomerIdentity other = activeCustomer(uniqueEmail());
        BankUser ownAccount = testAccount("SAVINGS", 1800);
        BankUser otherAccount = testAccount("SAVINGS", 2500);
        link(owner, ownAccount);
        link(other, otherAccount);
        MockHttpSession session = login(owner.getEmail(), TEST_PASSWORD);

        mockMvc.perform(get("/api/accounts").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accountNumber").value(ownAccount.getAccountNumber()));
        mockMvc.perform(get("/api/accounts/{number}", otherAccount.getAccountNumber())
                        .session(session))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/transactions/account/{number}", otherAccount.getAccountNumber())
                        .session(session))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/overview").session(session))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void transferIsAtomicAndAnIdempotentRetryDoesNotDebitTwice() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        BankUser sender = testAccount("SAVINGS", 2200);
        BankUser recipient = testAccount("SAVINGS", 700);
        link(customer, sender);
        MockHttpSession session = login(customer.getEmail(), TEST_PASSWORD);
        String key = UUID.randomUUID().toString();
        String request = """
                {
                  "fromAccountNumber": "%s",
                  "toAccountNumber": "%s",
                  "amount": 500.0,
                  "remarks": "Integration transfer"
                }
                """.formatted(sender.getAccountNumber(), recipient.getAccountNumber());

        mockMvc.perform(post("/api/transactions/transfer")
                        .session(session)
                        .with(csrf())
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(post("/api/transactions/transfer")
                        .session(session)
                        .with(csrf())
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        assertEquals(1700.0, accountRepository.findById(sender.getAccountNumber()).orElseThrow().getBalance());
        assertEquals(1200.0, accountRepository.findById(recipient.getAccountNumber()).orElseThrow().getBalance());
        assertEquals(2, transactionRepository
                .findByAccountNumberOrderByTransactionDateDescTransactionIdDesc(
                        sender.getAccountNumber()).size()
                + transactionRepository
                .findByAccountNumberOrderByTransactionDateDescTransactionIdDesc(
                        recipient.getAccountNumber()).size());
    }

    @Test
    void transferMayUseTheFullBalanceWithoutLeavingTheSenderNegative() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        BankUser sender = testAccount("SAVINGS", 500);
        BankUser recipient = testAccount("CURRENT", 0);
        link(customer, sender);
        MockHttpSession session = login(customer.getEmail(), TEST_PASSWORD);

        mockMvc.perform(post("/api/transactions/transfer")
                                .session(session)
                                .with(csrf())
                                .header("Idempotency-Key", UUID.randomUUID().toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "fromAccountNumber": "%s",
                                          "toAccountNumber": "%s",
                                          "amount": 500.00
                                        }
                                        """.formatted(sender.getAccountNumber(), recipient.getAccountNumber())))
                        .andExpect(status().isOk());

        assertEquals(0.0, accountRepository.findById(sender.getAccountNumber())
                        .orElseThrow().getBalance());
        assertEquals(500.0, accountRepository.findById(recipient.getAccountNumber())
                        .orElseThrow().getBalance());
    }
}
