package com.bank.service;

import com.bank.model.AccountRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AccountRequestEmailService {
    private static final Logger log = LoggerFactory.getLogger(AccountRequestEmailService.class);

    private final Optional<JavaMailSender> mailSender;
    private final String adminEmail;
    private final String dashboardUrl;

    public AccountRequestEmailService(Optional<JavaMailSender> mailSender,
                                      @Value("${app.bootstrap-admin.email:}") String adminEmail,
                                      @Value("${app.admin-dashboard-url:http://localhost:5173/#account-requests}") String dashboardUrl) {
        this.mailSender = mailSender;
        this.adminEmail = adminEmail;
        this.dashboardUrl = dashboardUrl;
    }

    public void notifyNewRequest(AccountRequest request) {
        if (adminEmail == null || adminEmail.isBlank()) return;
        String body = "Hello Admin,\n\nA new bank account request has been submitted.\n\n"
                + "Customer Name: " + request.getCustomer().getFullName() + "\n"
                + "Customer Email: " + request.getCustomer().getEmail() + "\n"
                + "Request ID: " + request.getId() + "\n"
                + "Account Type: " + request.getAccountType() + "\n"
                + "Request Status: PENDING\n\n"
                + "Review in the Admin Dashboard: " + dashboardUrl;
        send(adminEmail, "New Bank Account Request - Action Required", body);
    }

    public void notifyDecision(AccountRequest request, boolean approved) {
        String recipient = request.getCustomer().getEmail();
        if (recipient == null || recipient.isBlank()) return;
        String subject = approved ? "Bank Account Request Approved" : "Bank Account Request Rejected";
        String body = "Hello " + request.getCustomer().getFullName() + ",\n\n"
                + "Your bank account request #" + request.getId() + " was "
                + (approved ? "approved." : "rejected.") + "\n"
                + (approved && request.getAccountNumber() != null
                ? "Account number: " + request.getAccountNumber() + "\n" : "")
                + (request.getReviewNote() != null ? "Review note: " + request.getReviewNote() + "\n" : "");
        send(recipient, subject, body);
    }

    private void send(String recipient, String subject, String body) {
        if (mailSender.isEmpty()) {
            log.info("Email delivery skipped because SMTP is not configured for {}", recipient);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(body);
            mailSender.get().send(message);
        } catch (RuntimeException exception) {
            log.warn("Email delivery failed for {}: {}", recipient, exception.getMessage());
        }
    }
}
