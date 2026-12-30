package com.bank.service;

import com.bank.model.CustomerIdentity;
import com.bank.repository.CustomerIdentityRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private final CustomerIdentityRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrap(CustomerIdentityRepository customerRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${app.bootstrap-admin.email:}") String adminEmail,
                          @Value("${app.bootstrap-admin.password:}") String adminPassword) {
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail.isBlank() && adminPassword.isBlank()) {
            return;
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            throw new IllegalStateException(
                    "Configure both ADMIN_EMAIL and ADMIN_PASSWORD to bootstrap the administrator");
        }
        if (adminPassword.length() < 12 || adminPassword.length() > 64
                || !adminPassword.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z\\d]).+$")) {
            throw new IllegalStateException("ADMIN_PASSWORD does not meet the password policy");
        }

        customerRepository.findByEmailIgnoreCase(adminEmail).ifPresentOrElse(customer -> {
            if (!"ADMIN".equals(customer.getRole())) {
                throw new IllegalStateException("Configured administrator email belongs to a customer");
            }
            customer.setPasswordHash(passwordEncoder.encode(adminPassword));
            customerRepository.save(customer);
        }, () -> {
            CustomerIdentity admin = new CustomerIdentity(
                    "Bank Administrator", adminEmail, "0000000000",
                    passwordEncoder.encode(adminPassword));
            admin.setRole("ADMIN");
            admin.setStatus("ACTIVE");
            customerRepository.save(admin);
        });
    }
}
