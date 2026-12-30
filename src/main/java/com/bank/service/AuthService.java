package com.bank.service;

import com.bank.dto.AccountDTO;
import com.bank.dto.AuthLoginRequestDTO;
import com.bank.dto.ChangePasswordRequestDTO;
import com.bank.dto.CustomerSessionDTO;
import com.bank.dto.ProfileUpdateRequestDTO;
import com.bank.dto.RegisterRequestDTO;
import com.bank.exception.InvalidTransactionException;
import com.bank.model.CustomerAccount;
import com.bank.model.CustomerIdentity;
import com.bank.repository.AccountRepository;
import com.bank.repository.CustomerAccountRepository;
import com.bank.repository.CustomerIdentityRepository;
import com.bank.repository.SecurityEventRepository;
import com.bank.security.CustomerPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class AuthService {

    private final CustomerIdentityRepository customerRepository;
    private final CustomerAccountRepository customerAccountRepository;
    private final AccountRepository accountRepository;
    private final SecurityEventRepository securityEventRepository;
    private final SecurityEventService securityEventService;
    private final CustomerProfilePhotoService profilePhotoService;
    private final CustomerNotificationService notificationService;
    private final BankSettingsService bankSettingsService;
    private final RateLimitService rateLimitService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    public AuthService(CustomerIdentityRepository customerRepository,
                       CustomerAccountRepository customerAccountRepository,
                       AccountRepository accountRepository,
                       SecurityEventRepository securityEventRepository,
                       SecurityEventService securityEventService,
                       CustomerProfilePhotoService profilePhotoService,
                       CustomerNotificationService notificationService,
                       BankSettingsService bankSettingsService,
                       RateLimitService rateLimitService,
                       AuthenticationManager authenticationManager,
                       PasswordEncoder passwordEncoder) {
        this.customerRepository = customerRepository;
        this.customerAccountRepository = customerAccountRepository;
        this.accountRepository = accountRepository;
        this.securityEventRepository = securityEventRepository;
        this.securityEventService = securityEventService;
        this.profilePhotoService = profilePhotoService;
        this.notificationService = notificationService;
        this.bankSettingsService = bankSettingsService;
        this.rateLimitService = rateLimitService;
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CustomerSessionDTO register(RegisterRequestDTO request, String clientIp) {
        rateLimitService.check("register-ip:" + safeIp(clientIp), 20, Duration.ofMinutes(15));
        String email = normalizeEmail(request.getEmail());
        String mobile = request.getMobile().trim();
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new InvalidTransactionException("Passwords do not match");
        }
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account with this email already exists");
        }
        if (customerRepository.existsByMobile(mobile)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account with this mobile number already exists");
        }

        CustomerIdentity customer = new CustomerIdentity(
                request.getFullName().trim(),
                email,
                mobile,
                passwordEncoder.encode(request.getPassword()));
        customer.setRole("CUSTOMER");
        customer.setStatus("PENDING");
        customer = customerRepository.saveAndFlush(customer);
        securityEventService.record("REGISTRATION", email, customer.getId(), safeIp(clientIp),
                "Customer profile created; review pending");
        notificationService.create(
                customer.getId(),
                "Application received",
                "Welcome to Thulasi Savings & Trust Bank. Your registration is pending administrator review.",
                "ONBOARDING",
                null,
                null);
        return toSession(customer);
    }

    @Transactional
    public LoginResult login(AuthLoginRequestDTO request, HttpServletRequest servletRequest) {
        String email = normalizeEmail(request.getEmail());
        String ip = safeIp(servletRequest.getRemoteAddr());
        rateLimitService.check("login-ip:" + ip, 40, Duration.ofMinutes(10));
        if (securityEventRepository.countByEventTypeAndEmailAndCreatedAtAfter(
                "LOGIN_FAILED", email, LocalDateTime.now().minusMinutes(15)) >= 5) {
            securityEventService.record("LOGIN_BLOCKED", email, null, ip,
                    "Temporary email-based sign-in throttling");
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many sign-in attempts. Try again later.");
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getPassword()));
            CustomerPrincipal principal = (CustomerPrincipal) authentication.getPrincipal();
            CustomerIdentity customer = customerRepository.findById(principal.getId())
                    .orElseThrow(() -> new InvalidTransactionException("Invalid email or password"));
            customer.setLastLoginAt(LocalDateTime.now());
            customerRepository.save(customer);
            securityEventService.record("LOGIN_SUCCESS", email, customer.getId(),
                    ip, "Sign-in successful");
            return new LoginResult(authentication, toSession(customer));
        } catch (AuthenticationException exception) {
            securityEventService.record("LOGIN_FAILED", email, null, ip,
                    "Invalid credentials or disabled account");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid email or password");
        }
    }

    @Transactional(readOnly = true)
    public CustomerSessionDTO currentSession(CustomerPrincipal principal) {
        CustomerIdentity customer = customerRepository.findById(principal.getId())
                .orElseThrow(() -> new InvalidTransactionException("User session is no longer valid"));
        return toSession(customer);
    }

    @Transactional
    public CustomerSessionDTO updateProfile(CustomerPrincipal principal,
                                            ProfileUpdateRequestDTO request) {
        CustomerIdentity customer = customerRepository.findById(principal.getId())
                .orElseThrow(() -> new InvalidTransactionException("User session is no longer valid"));
        String mobile = request.getMobile().trim();
        if (customerRepository.existsByMobileAndIdNot(mobile, customer.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account with this mobile number already exists");
        }
        customer.setFullName(request.getFullName().trim());
        customer.setMobile(mobile);
        customerRepository.save(customer);

        List<String> accountNumbers = customerAccountRepository
                .findByCustomer_IdOrderByLinkedAtDesc(customer.getId()).stream()
                .map(CustomerAccount::getAccountNumber)
                .toList();
        accountRepository.findAllById(accountNumbers).forEach(account -> {
            account.setName(customer.getFullName());
            account.setMobile(customer.getMobile());
        });
        return toSession(customer);
    }

    @Transactional
    public void changePassword(CustomerPrincipal principal, ChangePasswordRequestDTO request, String clientIp) {
        rateLimitService.check("change-pw:" + principal.getId(), 10, Duration.ofMinutes(15));
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new InvalidTransactionException("New passwords do not match");
        }
        CustomerIdentity customer = customerRepository.findById(principal.getId())
                .orElseThrow(() -> new InvalidTransactionException("User session is no longer valid"));
        if (!passwordEncoder.matches(request.currentPassword(), customer.getPasswordHash())) {
            throw new InvalidTransactionException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), customer.getPasswordHash())) {
            throw new InvalidTransactionException("New password must be different from your current password");
        }
        customer.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        customerRepository.save(customer);
        securityEventService.record("PASSWORD_CHANGED", customer.getEmail(), customer.getId(),
                safeIp(clientIp), "Password updated from profile settings");
        notificationService.create(
                customer.getId(),
                "Password changed",
                "Your sign-in password was updated successfully.",
                "SECURITY",
                null,
                null);
    }

    private CustomerSessionDTO toSession(CustomerIdentity customer) {
        List<AccountDTO> accounts = customerAccountRepository
                .findByCustomer_IdOrderByLinkedAtDesc(customer.getId()).stream()
                .map(CustomerAccount::getAccountNumber)
                .map(accountRepository::findById)
                .flatMap(java.util.Optional::stream)
                .map(account -> {
                    AccountDTO dto = new AccountDTO();
                    dto.setName(account.getName());
                    dto.setMobile(account.getMobile());
                    dto.setEmail(account.getEmail());
                    dto.setAddress(account.getAddress());
                    dto.setAccountNumber(account.getAccountNumber());
                    dto.setAccountType(account.getAccountType());
                    dto.setBalance(account.getBalance());
                    dto.setStatus(account.getStatus());
                    dto.setMinimumBalance(bankSettingsService
                            .effectiveMinBalance(account.getAccountNumber(), account.getAccountType())
                            .doubleValue());
                    dto.setDailyWithdrawalLimit(bankSettingsService
                            .effectiveDailyWithdrawalLimit(account.getAccountNumber())
                            .doubleValue());
                    dto.setDailyTransferLimit(bankSettingsService
                            .effectiveDailyTransferLimit(account.getAccountNumber())
                            .doubleValue());
                    return dto;
                })
                .toList();
        return new CustomerSessionDTO(
                customer.getId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getMobile(),
                customer.getRole(),
                customer.getStatus(),
                customer.getCreatedAt(),
                customer.getLastLoginAt(),
                profilePhotoService.exists(customer.getId()),
                accounts);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String safeIp(String ip) {
        return ip == null || ip.isBlank() ? "unknown" : ip;
    }

    public record LoginResult(Authentication authentication, CustomerSessionDTO session) {
    }
}
