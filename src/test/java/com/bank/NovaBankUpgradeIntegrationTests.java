package com.bank;

import com.bank.model.BankUser;
import com.bank.model.CustomerIdentity;
import com.bank.repository.AdminAuditLogRepository;
import com.bank.repository.CustomerNotificationRepository;
import com.bank.service.RateLimitService;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NovaBankUpgradeIntegrationTests extends BankingIntegrationTestSupport {

    @Autowired
    private CustomerNotificationRepository notificationRepository;

    @Autowired
    private AdminAuditLogRepository auditLogRepository;

    @Autowired
    private RateLimitService rateLimitService;

    @BeforeEach
    void clearRateLimits() {
        rateLimitService.reset();
    }

    @Test
    void publicSettingsAndSalaryAccountOpeningWorkEndToEnd() throws Exception {
        mockMvc.perform(get("/api/settings/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bankName").value("Thulasi Savings & Trust Bank"))
                .andExpect(jsonPath("$.supportedAccountTypes[2]").value("SALARY"));

        CustomerIdentity customer = activeCustomer(uniqueEmail());
        MockHttpSession customerSession = login(customer.getEmail(), TEST_PASSWORD);
        mockMvc.perform(post("/api/account-requests")
                        .session(customerSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountType\":\"SALARY\",\"reason\":\"Monthly salary\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountType").value("SALARY"));
    }

    @Test
    void forgotResetAndChangePasswordWorkflowEnforcesTokenReuseProtection() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());

        MvcResult forgotRes = mockMvc.perform(post("/api/auth/forgot-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", customer.getEmail()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.devResetToken").isNotEmpty())
                .andReturn();

        String token = objectMapper.readTree(forgotRes.getResponse().getContentAsString())
                .get("devResetToken").asText();
        String newPassword = "Reset-Password-2026!";

        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", token,
                                "newPassword", newPassword,
                                "confirmPassword", newPassword))))
                .andExpect(status().isOk());

        // Reusing the same token must fail
        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", token,
                                "newPassword", "Another-Pass-2026!",
                                "confirmPassword", "Another-Pass-2026!"))))
                .andExpect(status().isBadRequest());

        MockHttpSession session = login(customer.getEmail(), newPassword);
        String finalPassword = "Final-Password-2026!";
        mockMvc.perform(post("/api/auth/change-password")
                        .session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", newPassword,
                                "newPassword", finalPassword,
                                "confirmPassword", finalPassword))))
                .andExpect(status().isOk());

        login(customer.getEmail(), finalPassword);
    }

    @Test
    void recipientLookupMasksOtherCustomersAndNotificationsAndReceiptsRespectOwnership() throws Exception {
        CustomerIdentity sender = activeCustomer(uniqueEmail());
        CustomerIdentity receiver = activeCustomer(uniqueEmail());
        receiver.setFullName("Karthik Menon");
        customerRepository.saveAndFlush(receiver);

        BankUser senderAcc = testAccount("SAVINGS", 3000);
        BankUser receiverAcc = testAccount("SALARY", 500);
        link(sender, senderAcc);
        link(receiver, receiverAcc);

        MockHttpSession senderSession = login(sender.getEmail(), TEST_PASSWORD);
        MockHttpSession receiverSession = login(receiver.getEmail(), TEST_PASSWORD);

        mockMvc.perform(get("/api/transactions/recipient-lookup")
                        .session(senderSession)
                        .param("accountNumber", receiverAcc.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownAccount").value(false))
                .andExpect(jsonPath("$.maskedHolderName").value(org.hamcrest.Matchers.containsString("*")));

        MvcResult transferRes = mockMvc.perform(post("/api/transactions/transfer")
                        .session(senderSession).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fromAccountNumber":"%s","toAccountNumber":"%s","amount":400.00,"remarks":"Rent share"}
                                """.formatted(senderAcc.getAccountNumber(), receiverAcc.getAccountNumber())))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode txnArr = objectMapper.readTree(transferRes.getResponse().getContentAsString());
        String outTxnId = txnArr.get(0).get("transactionId").asText();

        mockMvc.perform(get("/api/transactions/{id}/receipt", outTxnId).session(senderSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value(outTxnId))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Receiver cannot view sender's outgoing receipt
        mockMvc.perform(get("/api/transactions/{id}/receipt", outTxnId).session(receiverSession))
                .andExpect(status().isNotFound());

        // Paginated search and CSV export
        mockMvc.perform(get("/api/transactions/search")
                        .session(senderSession)
                        .param("query", outTxnId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/transactions/export").session(senderSession))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));

        assertTrue(notificationRepository.countByCustomerIdAndReadFalse(sender.getId()) >= 1);
        assertTrue(notificationRepository.countByCustomerIdAndReadFalse(receiver.getId()) >= 1);

        mockMvc.perform(get("/api/notifications").session(senderSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void adminSettingsAccountLimitsAndLedgerAdjustmentEnforceRulesAndAudit() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        BankUser account = testAccount("SAVINGS", 1000);
        link(customer, account);

        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");
        MockHttpSession customerSession = login(customer.getEmail(), TEST_PASSWORD);

        // Update account limits with min balance 500 and daily withdrawal limit 300
        mockMvc.perform(patch("/api/admin/accounts/{num}/limits", account.getAccountNumber())
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"minBalanceOverride":500.00,"dailyWithdrawalLimit":300.00,"dailyTransferLimit":400.00,"reason":"Risk policy override"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effectiveMinBalance").value(500.0));

        // Exceeds daily withdrawal limit of 300
        mockMvc.perform(post("/api/accounts/withdraw")
                        .session(customerSession).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"%s\",\"amount\":350.00}".formatted(account.getAccountNumber())))
                .andExpect(status().isBadRequest());

        // Succeeds within limit
        mockMvc.perform(post("/api/accounts/withdraw")
                        .session(customerSession).with(csrf())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"%s\",\"amount\":250.00}".formatted(account.getAccountNumber())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(750.0));

        // Admin ledger adjustment
        mockMvc.perform(post("/api/admin/accounts/{num}/adjust", account.getAccountNumber())
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"direction\":\"CREDIT\",\"amount\":150.00,\"reason\":\"Reversal of simulated fee\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionType").value("LEDGER ADJUSTMENT CR"));

        assertEquals(900.0, accountRepository.findById(account.getAccountNumber()).orElseThrow().getBalance());

        // Update bank settings
        mockMvc.perform(put("/api/admin/settings")
                        .session(adminSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("bankName", "Thulasi Savings & Trust Bank"),
                                Map.entry("tagline", "Next-Gen Simulated Banking"),
                                Map.entry("operationalNotice", "Scheduled demo check"),
                                Map.entry("supportedAccountTypes", List.of("SAVINGS", "CURRENT", "SALARY")),
                                Map.entry("savingsMinBalance", 0),
                                Map.entry("currentMinBalance", 100),
                                Map.entry("salaryMinBalance", 0),
                                Map.entry("maxDepositAmount", 99999.99),
                                Map.entry("maxWithdrawalAmount", 99999.99),
                                Map.entry("maxTransferAmount", 99999.99),
                                Map.entry("dailyWithdrawalLimit", 200000),
                                Map.entry("dailyTransferLimit", 250000),
                                Map.entry("requireAdminApprovalForAccounts", true)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalNotice").value("Scheduled demo check"));

        // Bank-wide admin accounts & overview include transfer volume & audit events
        mockMvc.perform(get("/api/admin/accounts").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountNumber").isNotEmpty());

        mockMvc.perform(get("/api/admin/overview").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTransferVolume").exists())
                .andExpect(jsonPath("$.dailyActivity").isArray());

        assertFalse(auditLogRepository.findTop100ByOrderByCreatedAtDesc().isEmpty());
    }

    @Test
    void forgotPasswordIsRateLimitedAfterRepeatedAttemptsForSameEmail() throws Exception {
        String email = uniqueEmail();
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/forgot-password")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("email", email))))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/auth/forgot-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email))))
                .andExpect(status().isTooManyRequests());
    }
}
