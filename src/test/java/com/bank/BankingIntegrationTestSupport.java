package com.bank;

import com.bank.model.BankUser;
import com.bank.model.CustomerAccount;
import com.bank.model.CustomerIdentity;
import com.bank.repository.AccountRepository;
import com.bank.repository.CustomerAccountRepository;
import com.bank.repository.CustomerIdentityRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class BankingIntegrationTestSupport {

    protected static final String TEST_PASSWORD = "Strong-Test-Password-42!";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected CustomerIdentityRepository customerRepository;

    @Autowired
    protected CustomerAccountRepository customerAccountRepository;

    @Autowired
    protected AccountRepository accountRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearPersistenceContext() {
        customerRepository.flush();
    }

    protected CustomerIdentity activeCustomer(String email) {
        CustomerIdentity customer = new CustomerIdentity(
                "Test Customer", email, uniqueMobile(), passwordEncoder.encode(TEST_PASSWORD));
        customer.setStatus("ACTIVE");
        return customerRepository.saveAndFlush(customer);
    }

    protected String uniqueMobile() {
        long num = 6000000000L + (Math.abs(UUID.randomUUID().getMostSignificantBits()) % 3999999999L);
        return String.valueOf(num);
    }

    protected BankUser testAccount(String accountType, double balance) {
        String accountNumber = "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 19);
        BankUser account = new BankUser(
                "Test Customer", "6301556955", "test@example.invalid", "Test Address",
                accountNumber, accountType, balance, "test-pin");
        return accountRepository.saveAndFlush(account);
    }

    protected void link(CustomerIdentity customer, BankUser account) {
        customerAccountRepository.saveAndFlush(
                new CustomerAccount(account.getAccountNumber(), customer));
    }

    protected MockHttpSession login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("email", email, "password", password));
        MockHttpServletRequestBuilder request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/auth/login")
                .with(csrf())
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content(body);
        return (MockHttpSession) mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession(false);
    }

    protected String uniqueEmail() {
        return "customer-" + UUID.randomUUID() + "@example.invalid";
    }
}
