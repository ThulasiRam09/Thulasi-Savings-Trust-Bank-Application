package com.bank;

import com.bank.model.BankUser;
import com.bank.model.CustomerIdentity;
import com.bank.repository.AccountRequestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountRequestIntegrationTests extends BankingIntegrationTestSupport {

    @Autowired
    private AccountRequestRepository accountRequestRepository;

    @Test
    void customerMayRequestMultipleAccountsAndAdminMustApproveBeforeTheyExist() throws Exception {
        CustomerIdentity owner = activeCustomer(uniqueEmail());
        CustomerIdentity other = activeCustomer(uniqueEmail());
        MockHttpSession customerSession = login(owner.getEmail(), TEST_PASSWORD);
        MockHttpSession otherSession = login(other.getEmail(), TEST_PASSWORD);

        mockMvc.perform(post("/api/account-requests").session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountType\":\"SAVINGS\",\"reason\":\"Savings\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestType").value("OPEN_ACCOUNT"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        mockMvc.perform(post("/api/account-requests").session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountType\":\"CURRENT\"}"))
                .andExpect(status().isOk());

        assertEquals(2, accountRequestRepository.count());
        mockMvc.perform(get("/api/account-requests").session(otherSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/admin/account-requests").session(customerSession))
                .andExpect(status().isForbidden());

        Long requestId = accountRequestRepository.findAll().stream()
                .filter(request -> "SAVINGS".equals(request.getAccountType()))
                .findFirst().orElseThrow().getId();
        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");
        mockMvc.perform(post("/api/admin/account-requests/{id}/approve", requestId)
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fundsVerified":true,"openingDeposit":500.00,
                                 "reason":"Opening funds verified"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.accountNumber").isNotEmpty());
        assertEquals(1, customerAccountRepository.countByCustomer_Id(owner.getId()));
        assertTrue(accountRequestRepository.findById(requestId).orElseThrow()
                .getAccountNumber() != null);
    }

    @Test
    void customerCanRequestAccountStatusChangeButOnlyAdminCanApplyIt() throws Exception {
        CustomerIdentity owner = activeCustomer(uniqueEmail());
        CustomerIdentity other = activeCustomer(uniqueEmail());
        BankUser account = testAccount("SAVINGS", 500);
        link(owner, account);
        MockHttpSession customerSession = login(owner.getEmail(), TEST_PASSWORD);
        MockHttpSession otherSession = login(other.getEmail(), TEST_PASSWORD);

        mockMvc.perform(post("/api/account-requests/status/{number}", account.getAccountNumber())
                        .session(otherSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestedStatus\":\"DISABLED\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/account-requests/status/{number}", account.getAccountNumber())
                        .session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestedStatus\":\"DISABLED\",\"reason\":\"Pause usage\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
        mockMvc.perform(post("/api/account-requests/status/{number}", account.getAccountNumber())
                        .session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestedStatus\":\"ACTIVE\"}"))
                .andExpect(status().isBadRequest());
        assertEquals("ACTIVE", accountRepository.findById(account.getAccountNumber())
                .orElseThrow().getStatus());

        Long requestId = accountRequestRepository.findAll().get(0).getId();
        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");
        mockMvc.perform(post("/api/admin/account-requests/{id}/approve", requestId)
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fundsVerified":true,"reason":"Approved"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        assertEquals("INACTIVE", accountRepository.findById(account.getAccountNumber())
                .orElseThrow().getStatus());
        mockMvc.perform(get("/api/accounts/{number}/balance", account.getAccountNumber())
                        .session(customerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        mockMvc.perform(post("/api/account-requests/status/{number}", account.getAccountNumber())
                        .session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestedStatus\":\"ACTIVE\",\"reason\":\"Resume usage\"}"))
                .andExpect(status().isOk());
        Long activateRequestId = accountRequestRepository.findAll().stream()
                .filter(request -> "PENDING".equals(request.getStatus()))
                .findFirst().orElseThrow().getId();
        mockMvc.perform(post("/api/admin/account-requests/{id}/approve", activateRequestId)
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fundsVerified\":true,\"reason\":\"Approved reactivation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestedStatus").value("ACTIVE"));
        assertEquals("ACTIVE", accountRepository.findById(account.getAccountNumber())
                .orElseThrow().getStatus());
    }

    @Test
    void administratorCanActivateDeactivateAndCloseOnlyZeroBalanceAccounts() throws Exception {
        CustomerIdentity owner = activeCustomer(uniqueEmail());
        BankUser account = testAccount("SAVINGS", 500);
        link(owner, account);
        MockHttpSession customerSession = login(owner.getEmail(), TEST_PASSWORD);
        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");

        mockMvc.perform(patch("/api/admin/accounts/{number}/status", account.getAccountNumber())
                        .session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestedStatus\":\"DISABLED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/admin/accounts/{number}/status", account.getAccountNumber())
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestedStatus\":\"DISABLED\"}"))
                .andExpect(status().isNoContent());
        assertEquals("INACTIVE", accountRepository.findById(account.getAccountNumber())
                .orElseThrow().getStatus());

        mockMvc.perform(delete("/api/admin/accounts/{number}", account.getAccountNumber())
                        .session(adminSession).with(csrf()))
                .andExpect(status().isBadRequest());
        assertEquals("INACTIVE", accountRepository.findById(account.getAccountNumber())
                .orElseThrow().getStatus());

        BankUser emptyAccount = testAccount("CURRENT", 0);
        link(owner, emptyAccount);
        mockMvc.perform(delete("/api/admin/accounts/{number}", emptyAccount.getAccountNumber())
                        .session(adminSession).with(csrf()))
                .andExpect(status().isNoContent());
        assertEquals("CLOSED", accountRepository.findById(emptyAccount.getAccountNumber())
                .orElseThrow().getStatus());
        assertEquals(0.0, accountRepository.findById(emptyAccount.getAccountNumber())
                .orElseThrow().getBalance());
    }

    @Test
    void rejectedAccountApplicationDoesNotCreateAnAccount() throws Exception {
        CustomerIdentity owner = activeCustomer(uniqueEmail());
        MockHttpSession customerSession = login(owner.getEmail(), TEST_PASSWORD);
        mockMvc.perform(post("/api/account-requests").session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountType\":\"CURRENT\"}"))
                .andExpect(status().isOk());
        Long requestId = accountRequestRepository.findAll().get(0).getId();
        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");

        mockMvc.perform(post("/api/admin/account-requests/{id}/reject", requestId)
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Additional documents required\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        assertEquals(0, customerAccountRepository.countByCustomer_Id(owner.getId()));
    }
}
