package com.bank.service;

import com.bank.dto.ForgotPasswordRequestDTO;
import com.bank.dto.ResetPasswordRequestDTO;
import com.bank.exception.InvalidTransactionException;
import com.bank.model.CustomerIdentity;
import com.bank.model.PasswordResetToken;
import com.bank.repository.CustomerIdentityRepository;
import com.bank.repository.PasswordResetTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_TTL_MINUTES = 30;

    private final CustomerIdentityRepository customerRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityEventService securityEventService;
    private final CustomerNotificationService notificationService;
    private final RateLimitService rateLimitService;
    private final Optional<JavaMailSender> mailSender;
    private final boolean exposeDevToken;

    public PasswordResetService(CustomerIdentityRepository customerRepository,
                                PasswordResetTokenRepository tokenRepository,
                                PasswordEncoder passwordEncoder,
                                SecurityEventService securityEventService,
                                CustomerNotificationService notificationService,
                                RateLimitService rateLimitService,
                                Optional<JavaMailSender> mailSender,
                                @Value("${app.password-reset.expose-dev-token:false}") boolean exposeDevToken) {
        this.customerRepository = customerRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityEventService = securityEventService;
        this.notificationService = notificationService;
        this.rateLimitService = rateLimitService;
        this.mailSender = mailSender;
        this.exposeDevToken = exposeDevToken;
    }

    @Transactional
    public Map<String, Object> requestReset(ForgotPasswordRequestDTO request, String clientIp) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        rateLimitService.check("forgot-ip:" + safeIp(clientIp), 15, Duration.ofMinutes(15));
        rateLimitService.check("forgot-email:" + email, 5, Duration.ofMinutes(15));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "If an account exists for this email, password reset instructions have been generated.");
        response.put("expiresInMinutes", TOKEN_TTL_MINUTES);

        Optional<CustomerIdentity> maybeCustomer = customerRepository.findByEmailIgnoreCase(email);
        if (maybeCustomer.isEmpty()) {
            return response;
        }
        CustomerIdentity customer = maybeCustomer.get();
        LocalDateTime now = LocalDateTime.now();

        // Invalidate previous unused tokens for this user
        tokenRepository.findByCustomer_IdAndUsedAtIsNull(customer.getId())
                .forEach(existing -> existing.setUsedAt(now));

        String rawToken = generateToken();
        String tokenHash = sha256Hex(rawToken);
        tokenRepository.save(new PasswordResetToken(
                customer, tokenHash, now.plusMinutes(TOKEN_TTL_MINUTES)));

        securityEventService.record("PASSWORD_RESET_REQUESTED", email, customer.getId(),
                safeIp(clientIp), "Password reset token issued");

        boolean emailSent = sendResetEmail(email, customer.getFullName(), rawToken);
        if (!emailSent && exposeDevToken) {
            response.put("devResetToken", rawToken);
            response.put("deliveryMode", "SIMULATED");
        } else {
            response.put("deliveryMode", emailSent ? "EMAIL" : "SUPPRESSED");
        }
        return response;
    }

    @Transactional
    public Map<String, String> resetPassword(ResetPasswordRequestDTO request, String clientIp) {
        rateLimitService.check("reset-ip:" + safeIp(clientIp), 15, Duration.ofMinutes(15));
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new InvalidTransactionException("New passwords do not match");
        }

        String tokenHash = sha256Hex(request.token().trim());
        PasswordResetToken resetToken = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidTransactionException("Invalid or expired password reset token"));

        LocalDateTime now = LocalDateTime.now();
        if (!resetToken.isUsable(now)) {
            throw new InvalidTransactionException("Invalid or expired password reset token");
        }

        CustomerIdentity customer = resetToken.getCustomer();
        customer.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        customerRepository.save(customer);

        resetToken.setUsedAt(now);
        tokenRepository.save(resetToken);

        securityEventService.record("PASSWORD_RESET_COMPLETED", customer.getEmail(),
                customer.getId(), safeIp(clientIp), "Password updated via reset token");
        notificationService.create(
                customer.getId(),
                "Password changed",
                "Your Thulasi Savings & Trust Bank password was reset successfully. If this wasn't you, contact support immediately.",
                "SECURITY",
                null,
                null);
        return Map.of("message", "Your password has been reset. You can now sign in with your new password.");
    }

    private boolean sendResetEmail(String recipient, String name, String rawToken) {
        if (mailSender.isEmpty()) {
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient);
            message.setSubject("Thulasi Savings & Trust Bank - Password Reset Token");
            message.setText("Hello " + name + ",\n\n"
                    + "Use the following one-time token to reset your password within "
                    + TOKEN_TTL_MINUTES + " minutes:\n\n"
                    + rawToken + "\n\n"
                    + "If you did not request a password reset, you can ignore this email.");
            mailSender.get().send(message);
            return true;
        } catch (RuntimeException ex) {
            log.warn("Password reset email delivery failed for {}: {}", recipient, ex.getMessage());
            return false;
        }
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    private String safeIp(String ip) {
        return ip == null || ip.isBlank() ? "unknown" : ip;
    }
}
