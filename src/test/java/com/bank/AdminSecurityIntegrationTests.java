package com.bank;

import com.bank.model.CustomerIdentity;
import com.bank.model.BankUser;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminSecurityIntegrationTests extends BankingIntegrationTestSupport {

    @Test
    void administratorSearchMatchesPartialNamesCaseInsensitivelyAndCombinesStatusAndId() throws Exception {
        CustomerIdentity thulasiram = activeCustomer(uniqueEmail());
        thulasiram.setFullName("Thulasiram Kumar");
        customerRepository.saveAndFlush(thulasiram);

        CustomerIdentity disabledRam = activeCustomer(uniqueEmail());
        disabledRam.setFullName("Ramesh Ram");
        disabledRam.setStatus("DISABLED");
        customerRepository.saveAndFlush(disabledRam);

        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");

        mockMvc.perform(get("/api/admin/users")
                        .session(adminSession)
                        .param("query", "  RAM  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/admin/users")
                        .session(adminSession)
                        .param("query", "ram")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Thulasiram Kumar"));
        mockMvc.perform(get("/api/admin/users")
                        .session(adminSession)
                        .param("query", String.valueOf(disabledRam.getId()))
                        .param("status", "DISABLED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Ramesh Ram"));
    }

    @Test
    void administratorCanSearchAndReviewCustomersButCustomerSessionIsRejectedAfterDisable() throws Exception {
        CustomerIdentity customer = activeCustomer(uniqueEmail());
        BankUser account = testAccount("SAVINGS", 25);
        link(customer, account);
        MockHttpSession customerSession = login(customer.getEmail(), TEST_PASSWORD);
        MockHttpSession adminSession = login("admin@test.invalid", "Test-Admin-Password-12!");

        mockMvc.perform(get("/api/admin/overview").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRegisteredUsers").isNumber());
        mockMvc.perform(get("/api/admin/users")
                        .session(adminSession)
                        .param("query", customer.getEmail()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value(customer.getEmail()));
        mockMvc.perform(get("/api/admin/users")
                        .session(adminSession)
                        .param("query", account.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value(customer.getEmail()));
        mockMvc.perform(get("/api/admin/users/{id}", customer.getId()).session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(customer.getId()));
        mockMvc.perform(get("/api/admin/overview").session(customerSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/users/{id}", customer.getId())
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Updated Customer\",\"mobile\":\"6301556956\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Customer"));
        mockMvc.perform(patch("/api/admin/users/{id}", customer.getId())
                        .session(customerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Not Allowed\",\"mobile\":\"6301556957\"}"))
                .andExpect(status().isForbidden());
        org.junit.jupiter.api.Assertions.assertEquals(
                "Updated Customer", accountRepository.findById(account.getAccountNumber())
                        .orElseThrow().getName());

        mockMvc.perform(patch("/api/admin/users/{id}/status", customer.getId())
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));

        mockMvc.perform(get("/api/auth/me").session(customerSession))
                .andExpect(status().isUnauthorized());
    }
}
