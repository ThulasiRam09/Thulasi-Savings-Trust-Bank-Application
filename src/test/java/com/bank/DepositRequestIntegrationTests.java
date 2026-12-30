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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DepositRequestIntegrationTests extends BankingIntegrationTestSupport {

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    void customerDepositCreditsImmediatelyAndAnIdempotentRetryDoesNotCreditTwice() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        BankUser account = testAccount("SAVINGS", 500);
        link(customer, account);
        MockHttpSession session = login(customer.getEmail(), TEST_PASSWORD);
        String idempotencyKey = UUID.randomUUID().toString();
        String request = transactionRequest(account.getAccountNumber(), "125.50");

        mockMvc.perform(post("/api/accounts/deposit")
                        .session(session).with(csrf())
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(625.50));
        mockMvc.perform(post("/api/accounts/deposit")
                        .session(session).with(csrf())
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk());

        assertEquals(625.50, accountRepository.findById(account.getAccountNumber())
                .orElseThrow().getBalance());
        assertEquals(1, transactionRepository
                .findByAccountNumberOrderByTransactionDateDescTransactionIdDesc(
                        account.getAccountNumber()).size());
    }

    @Test
    void depositValidatesOwnershipAndTransactionLimits() throws Exception {
        CustomerIdentity owner = activeCustomer(uniqueEmail());
        CustomerIdentity other = activeCustomer(uniqueEmail());
        BankUser ownAccount = testAccount("SAVINGS", 50);
        BankUser otherAccount = testAccount("SAVINGS", 75);
        link(owner, ownAccount);
        link(other, otherAccount);
        MockHttpSession session = login(owner.getEmail(), TEST_PASSWORD);

        postDeposit(session, ownAccount, "99999.99", UUID.randomUUID().toString())
                .andExpect(status().isOk());
        postDeposit(session, ownAccount, "100000.00", UUID.randomUUID().toString())
                .andExpect(status().isBadRequest());
        postDeposit(session, ownAccount, "0", UUID.randomUUID().toString())
                .andExpect(status().isBadRequest());
        postDeposit(session, ownAccount, "-1", UUID.randomUUID().toString())
                .andExpect(status().isBadRequest());
        postDeposit(session, ownAccount, "1.001", UUID.randomUUID().toString())
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/accounts/deposit")
                        .session(session).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionRequest(otherAccount.getAccountNumber(), "10")))
                .andExpect(status().isNotFound());

        ownAccount.setStatus("FROZEN");
        accountRepository.saveAndFlush(ownAccount);
        postDeposit(session, ownAccount, "10.00", UUID.randomUUID().toString())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Your account is currently frozen. Please contact the bank administrator."));
    }

    @Test
    void withdrawalCanReachZeroButCannotOverdrawOrBeCalledByAnAdmin() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        BankUser account = testAccount("SAVINGS", 500);
        link(customer, account);
        MockHttpSession session = login(customer.getEmail(), TEST_PASSWORD);

        mockMvc.perform(post("/api/accounts/withdraw")
                        .session(session).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionRequest(account.getAccountNumber(), "499.99")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.01));
        mockMvc.perform(post("/api/accounts/withdraw")
                        .session(session).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionRequest(account.getAccountNumber(), "0.01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
        mockMvc.perform(post("/api/accounts/withdraw")
                        .session(session).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionRequest(account.getAccountNumber(), "0.01")))
                .andExpect(status().isBadRequest());

        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");
        mockMvc.perform(post("/api/accounts/withdraw")
                        .session(adminSession).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionRequest(account.getAccountNumber(), "0.01")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/accounts/deposit")
                        .session(adminSession).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionRequest(account.getAccountNumber(), "0.01")))
                .andExpect(status().isForbidden());
    }

    @Test
    void legacyManualDepositApprovalEndpointsAreNoLongerAvailable() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        MockHttpSession customerSession = login(customer.getEmail(), TEST_PASSWORD);

        mockMvc.perform(post("/api/deposit-requests")
                        .session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed());

        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");
        mockMvc.perform(post("/api/admin/deposit-requests/1/approve")
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
    }

    private org.springframework.test.web.servlet.ResultActions postDeposit(
            MockHttpSession session, BankUser account, String amount, String key) throws Exception {
        return mockMvc.perform(post("/api/accounts/deposit")
                .session(session).with(csrf())
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(transactionRequest(account.getAccountNumber(), amount)));
    }

    private String transactionRequest(String accountNumber, String amount) {
        return """
                {"accountNumber":"%s","amount":%s}
                """.formatted(accountNumber, amount);
    }
}
