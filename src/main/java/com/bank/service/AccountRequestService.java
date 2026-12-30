package com.bank.service;

import com.bank.dto.AccountOpeningRequestDTO;
import com.bank.dto.AccountRequestReviewDTO;
import com.bank.dto.AccountRequestViewDTO;
import com.bank.dto.AccountStatusRequestDTO;
import com.bank.dto.CreateAccountRequestDTO;
import com.bank.exception.InvalidTransactionException;
import com.bank.exception.ResourceNotFoundException;
import com.bank.model.AccountRequest;
import com.bank.model.AdminAuditLog;
import com.bank.model.BankUser;
import com.bank.model.CustomerIdentity;
import com.bank.repository.AccountRepository;
import com.bank.repository.AccountRequestRepository;
import com.bank.repository.AdminAuditLogRepository;
import com.bank.repository.CustomerAccountRepository;
import com.bank.repository.CustomerIdentityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountRequestService {

    private final AccountRequestRepository requestRepository;
    private final CustomerIdentityRepository customerRepository;
    private final CustomerAccountRepository customerAccountRepository;
    private final AccountRepository accountRepository;
    private final AdminAuditLogRepository auditLogRepository;
    private final CustomerAccountService customerAccountService;
    private final AdminNotificationService notificationService;
    private final CustomerNotificationService customerNotificationService;
    private final BankSettingsService bankSettingsService;
    private final AccountRequestEmailService emailService;

    public AccountRequestService(AccountRequestRepository requestRepository,
                                 CustomerIdentityRepository customerRepository,
                                 CustomerAccountRepository customerAccountRepository,
                                 AccountRepository accountRepository,
                                 AdminAuditLogRepository auditLogRepository,
                                 CustomerAccountService customerAccountService,
                                 AdminNotificationService notificationService,
                                 CustomerNotificationService customerNotificationService,
                                 BankSettingsService bankSettingsService,
                                 AccountRequestEmailService emailService) {
        this.requestRepository = requestRepository;
        this.customerRepository = customerRepository;
        this.customerAccountRepository = customerAccountRepository;
        this.accountRepository = accountRepository;
        this.auditLogRepository = auditLogRepository;
        this.customerAccountService = customerAccountService;
        this.notificationService = notificationService;
        this.customerNotificationService = customerNotificationService;
        this.bankSettingsService = bankSettingsService;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public List<AccountRequestViewDTO> ownRequests(Long customerId) {
        return requestRepository.findByCustomer_IdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AccountRequestViewDTO> allRequests() {
        return requestRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public AccountRequestViewDTO requestOpen(Long customerId, CreateAccountRequestDTO dto) {
        CustomerIdentity customer = findCustomer(customerId);
        if (!"ACTIVE".equals(customer.getStatus())) {
            throw new InvalidTransactionException("Your customer profile must be active to request another account");
        }
        String accountType = dto.accountType().trim().toUpperCase();
        if (!bankSettingsService.isAccountTypeSupported(accountType)) {
            throw new InvalidTransactionException(
                    accountType + " accounts are currently disabled by bank policy");
        }
        AccountRequest request = AccountRequest.open(customer, accountType, cleanReason(dto.reason()));
        request = requestRepository.save(request);

        boolean requireApproval = bankSettingsService.getSettings().isRequireAdminApprovalForAccounts();
        if (!requireApproval) {
            AccountOpeningRequestDTO opening = new AccountOpeningRequestDTO();
            opening.setAccountType(accountType);
            opening.setOpeningDeposit(BigDecimal.ZERO.setScale(2));
            opening.setFundingVerified(true);
            var openedAccount = customerAccountService.openAccount(customerId, opening);
            request.approve(null, "Auto-approved under current self-service account policy",
                    openedAccount.getAccountNumber());
            request = requestRepository.save(request);
            notificationService.create(
                    "Self-service account opened",
                    customer.getFullName() + " opened a " + accountType + " account ("
                            + openedAccount.getAccountNumber() + ").",
                    "ACCOUNT_OPENED", customer.getId(), request.getId(), openedAccount.getAccountNumber());
            return toDTO(request);
        }

        emailService.notifyNewRequest(request);
        notificationService.create(
                "New account request",
                customer.getFullName() + " requested a " + accountType + " account.",
                "ACCOUNT_REQUEST", customer.getId(), request.getId(), null);
        customerNotificationService.create(
                customerId,
                "Account request submitted",
                "Your request for a " + accountType.toLowerCase() + " account is awaiting administrator review.",
                "ACCOUNT_REQUEST",
                String.valueOf(request.getId()),
                null);
        return toDTO(request);
    }

    @Transactional
    public AccountRequestViewDTO requestStatusChange(
            Long customerId, String accountNumber, AccountStatusRequestDTO dto) {
        customerAccountService.requireOwnership(customerId, accountNumber);
        BankUser account = accountRepository.findById(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        String requestedStatus = dto.requestedStatus().trim().toUpperCase();
        if ("CLOSED".equals(account.getStatus())) {
            throw new InvalidTransactionException("Closed accounts cannot be reactivated");
        }
        if (requestedStatus.equals(account.getStatus())) {
            throw new InvalidTransactionException("Account is already " + requestedStatus.toLowerCase());
        }
        if (requestRepository.existsByCustomer_IdAndRequestTypeAndAccountNumberAndStatus(
                customerId, "STATUS_CHANGE", accountNumber, "PENDING")) {
            throw new InvalidTransactionException("This account already has a pending status request");
        }
        CustomerIdentity customer = findCustomer(customerId);
        AccountRequest request = AccountRequest.changeStatus(
                customer, accountNumber, requestedStatus, cleanReason(dto.reason()));
        request = requestRepository.save(request);
        notificationService.create(
                "Account status request",
                customer.getFullName() + " requested " + requestedStatus.toLowerCase()
                        + " for account " + accountNumber + ".",
                "ACCOUNT_STATUS", customer.getId(), request.getId(), accountNumber);
        return toDTO(request);
    }

    @Transactional
    public AccountRequestViewDTO approve(
            Long adminId, Long requestId, BigDecimal openingDeposit, String reviewNote) {
        AccountRequest request = pendingRequest(requestId);
        String note = reviewNote.trim();

        if ("OPEN_ACCOUNT".equals(request.getRequestType())) {
            if (openingDeposit == null) {
                throw new InvalidTransactionException("A verified opening deposit is required");
            }
            AccountOpeningRequestDTO opening = new AccountOpeningRequestDTO();
            opening.setAccountType(request.getAccountType());
            opening.setOpeningDeposit(openingDeposit);
            opening.setFundingVerified(true);
            var openedAccount = customerAccountService.openAccount(
                    request.getCustomer().getId(), opening);
            request.approve(adminId, note, openedAccount.getAccountNumber());
            audit(adminId, request.getCustomer().getId(), "ACCOUNT_REQUEST_APPROVED",
                    "Opened " + request.getAccountType() + " account "
                            + openedAccount.getAccountNumber() + " from request #" + requestId
                            + " (" + truncate(note, 120) + ")");
        } else if ("STATUS_CHANGE".equals(request.getRequestType())) {
            applyRequestedStatus(request.getCustomer().getId(), request.getAccountNumber(),
                    request.getRequestedStatus());
            request.approve(adminId, note, null);
            audit(adminId, request.getCustomer().getId(), "ACCOUNT_STATUS_REQUEST_APPROVED",
                    request.getRequestedStatus() + " for account " + request.getAccountNumber()
                            + " (" + truncate(note, 120) + ")");
            customerNotificationService.create(
                    request.getCustomer().getId(),
                    "Account status updated",
                    "Your request to set account " + request.getAccountNumber() + " to "
                            + request.getRequestedStatus() + " was approved.",
                    "ACCOUNT_STATUS",
                    String.valueOf(requestId),
                    request.getAccountNumber());
        } else {
            throw new InvalidTransactionException("Unsupported account request type");
        }
        emailService.notifyDecision(request, true);
        notificationService.create(
                "Account request approved",
                "Request #" + requestId + " was approved.",
                "ACCOUNT_REQUEST_APPROVED", request.getCustomer().getId(),
                requestId, request.getAccountNumber());
        return toDTO(request);
    }

    @Transactional
    public AccountRequestViewDTO cancel(Long customerId, Long requestId) {
        AccountRequest request = pendingRequest(requestId);
        if (!request.getCustomer().getId().equals(customerId)) {
            throw new ResourceNotFoundException("Account request not found");
        }
        request.cancel();
        requestRepository.save(request);
        return toDTO(request);
    }

    @Transactional
    public AccountRequestViewDTO reject(
            Long adminId, Long requestId, AccountRequestReviewDTO review) {
        AccountRequest request = pendingRequest(requestId);
        String note = review.reason().trim();
        request.reject(adminId, note);
        audit(adminId, request.getCustomer().getId(), "ACCOUNT_REQUEST_REJECTED",
                "Request #" + requestId + " (" + request.getRequestType() + ") rejected: "
                        + truncate(note, 190));
        emailService.notifyDecision(request, false);
        notificationService.create(
                "Account request rejected",
                "Request #" + requestId + " was rejected: " + truncate(note, 190),
                "ACCOUNT_REQUEST_REJECTED", request.getCustomer().getId(),
                requestId, request.getAccountNumber());
        customerNotificationService.create(
                request.getCustomer().getId(),
                "Account request declined",
                "Request #" + requestId + " was declined: " + truncate(note, 220),
                "ACCOUNT_REQUEST_REJECTED",
                String.valueOf(requestId),
                request.getAccountNumber());
        return toDTO(request);
    }

    @Transactional
    public void adminSetStatus(Long adminId, String accountNumber, String status) {
        adminSetStatus(adminId, accountNumber, status, null);
    }

    @Transactional
    public void adminSetStatus(Long adminId, String accountNumber, String status, String reason) {
        String nextStatus = status.trim().toUpperCase();
        if ("DISABLED".equals(nextStatus)) {
            nextStatus = "INACTIVE";
        }
        if (!List.of("ACTIVE", "FROZEN", "INACTIVE").contains(nextStatus)) {
            throw new InvalidTransactionException("Account status must be ACTIVE, FROZEN, or INACTIVE");
        }
        BankUser account = accountRepository.findByIdForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if ("CLOSED".equals(account.getStatus())) {
            throw new InvalidTransactionException("A closed account cannot be reactivated");
        }
        String previousStatus = account.getStatus();
        account.setStatus(nextStatus);
        Long customerId = customerAccountRepository.findById(accountNumber)
                .map(link -> link.getCustomer().getId())
                .orElse(null);
        String reasonSuffix = (reason != null && !reason.isBlank()) ? " · Reason: " + reason.trim() : "";
        audit(adminId, customerId, "ACCOUNT_STATUS_CHANGED",
                accountNumber + ": " + previousStatus + " -> " + nextStatus + reasonSuffix);
        if (customerId != null) {
            customerNotificationService.create(
                    customerId,
                    "Account status changed to " + nextStatus,
                    "Account " + accountNumber + " status changed from " + previousStatus + " to " + nextStatus
                            + (reason != null && !reason.isBlank() ? ". Note: " + reason.trim() : "."),
                    "ACCOUNT_STATUS",
                    null,
                    accountNumber);
        }
    }

    @Transactional
    public void adminClose(Long adminId, String accountNumber) {
        BankUser account = accountRepository.findByIdForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if ("CLOSED".equals(account.getStatus())) {
            throw new InvalidTransactionException("Account is already closed");
        }
        if (account.getBalanceAmount().signum() != 0) {
            throw new InvalidTransactionException(
                    "Transfer or withdraw the remaining balance before closing this account");
        }
        account.setStatus("CLOSED");
        Long customerId = customerAccountRepository.findById(accountNumber)
                .map(link -> link.getCustomer().getId())
                .orElse(null);
        audit(adminId, customerId, "ACCOUNT_CLOSED",
                accountNumber + " was closed; account and transaction records are retained");
        if (customerId != null) {
            customerNotificationService.create(
                    customerId,
                    "Account closed",
                    "Account " + accountNumber + " has been closed. All historical records remain available.",
                    "ACCOUNT_CLOSED",
                    null,
                    accountNumber);
        }
    }

    private void applyRequestedStatus(Long customerId, String accountNumber, String status) {
        customerAccountService.requireOwnership(customerId, accountNumber);
        BankUser account = accountRepository.findByIdForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        String nextStatus = "DISABLED".equals(status) ? "INACTIVE" : status;
        if ("CLOSED".equals(account.getStatus())) {
            throw new InvalidTransactionException("Closed accounts cannot be reactivated");
        }
        if (nextStatus.equals(account.getStatus())) {
            throw new InvalidTransactionException("Account status has already changed to "
                    + nextStatus.toLowerCase());
        }
        account.setStatus(nextStatus);
    }

    private AccountRequest pendingRequest(Long requestId) {
        AccountRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Account request not found"));
        if (!"PENDING".equals(request.getStatus())) {
            throw new InvalidTransactionException("This account request has already been reviewed");
        }
        return request;
    }

    private CustomerIdentity findCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .filter(customer -> "CUSTOMER".equals(customer.getRole()))
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    private String cleanReason(String reason) {
        return reason == null || reason.isBlank() ? null : truncate(reason.trim(), 255);
    }

    private String truncate(String value, int length) {
        return value.length() <= length ? value : value.substring(0, length);
    }

    private void audit(Long adminId, Long targetId, String action, String details) {
        auditLogRepository.save(new AdminAuditLog(adminId, targetId, action, truncate(details, 255)));
    }

    private AccountRequestViewDTO toDTO(AccountRequest request) {
        CustomerIdentity customer = request.getCustomer();
        return new AccountRequestViewDTO(
                request.getId(), customer.getId(), customer.getFullName(), customer.getEmail(),
                request.getRequestType(), request.getAccountType(), request.getAccountNumber(),
                request.getRequestedStatus(), request.getReason(), request.getStatus(),
                request.getCreatedAt(), request.getReviewedAt(), request.getReviewedBy(),
                request.getReviewNote());
    }
}
