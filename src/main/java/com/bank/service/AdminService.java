package com.bank.service;

import com.bank.dto.AccountDTO;
import com.bank.dto.AccountLimitsUpdateDTO;
import com.bank.dto.AccountOpeningRequestDTO;
import com.bank.dto.AdminAccountDTO;
import com.bank.dto.AdminAuditDTO;
import com.bank.dto.AdminCustomerUpdateDTO;
import com.bank.dto.AdminOverviewDTO;
import com.bank.dto.AdminUserDTO;
import com.bank.dto.AdminUserDetailDTO;
import com.bank.dto.DailyActivityPointDTO;
import com.bank.dto.LedgerAdjustmentRequestDTO;
import com.bank.dto.SecurityEventDTO;
import com.bank.dto.TransactionDTO;
import com.bank.dto.UserStatusRequestDTO;
import com.bank.exception.InsufficientBalanceException;
import com.bank.exception.InvalidTransactionException;
import com.bank.exception.ResourceNotFoundException;
import com.bank.model.AccountPolicy;
import com.bank.model.AdminAuditLog;
import com.bank.model.BankUser;
import com.bank.model.CustomerAccount;
import com.bank.model.CustomerIdentity;
import com.bank.model.SecurityEvent;
import com.bank.model.Transaction;
import com.bank.repository.AccountPolicyRepository;
import com.bank.repository.AccountRepository;
import com.bank.repository.AccountRequestRepository;
import com.bank.repository.AdminAuditLogRepository;
import com.bank.repository.CustomerAccountRepository;
import com.bank.repository.CustomerIdentityRepository;
import com.bank.repository.SecurityEventRepository;
import com.bank.repository.TransactionRepository;
import com.bank.util.TransactionIdGenerator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final CustomerIdentityRepository customerRepository;
    private final CustomerAccountRepository customerAccountRepository;
    private final AccountRepository accountRepository;
    private final AccountPolicyRepository policyRepository;
    private final TransactionRepository transactionRepository;
    private final SecurityEventRepository securityEventRepository;
    private final AdminAuditLogRepository auditLogRepository;
    private final CustomerAccountService customerAccountService;
    private final AccountRequestRepository accountRequestRepository;
    private final BankSettingsService bankSettingsService;
    private final CustomerNotificationService customerNotificationService;

    public AdminService(CustomerIdentityRepository customerRepository,
                        CustomerAccountRepository customerAccountRepository,
                        AccountRepository accountRepository,
                        AccountPolicyRepository policyRepository,
                        TransactionRepository transactionRepository,
                        SecurityEventRepository securityEventRepository,
                        AdminAuditLogRepository auditLogRepository,
                        CustomerAccountService customerAccountService,
                        AccountRequestRepository accountRequestRepository,
                        BankSettingsService bankSettingsService,
                        CustomerNotificationService customerNotificationService) {
        this.customerRepository = customerRepository;
        this.customerAccountRepository = customerAccountRepository;
        this.accountRepository = accountRepository;
        this.policyRepository = policyRepository;
        this.transactionRepository = transactionRepository;
        this.securityEventRepository = securityEventRepository;
        this.auditLogRepository = auditLogRepository;
        this.customerAccountService = customerAccountService;
        this.accountRequestRepository = accountRequestRepository;
        this.bankSettingsService = bankSettingsService;
        this.customerNotificationService = customerNotificationService;
    }

    @Transactional(readOnly = true)
    public AdminOverviewDTO overview() {
        long totalUsers = customerRepository.countByRole("CUSTOMER");
        long activeUsers = customerRepository.countByRoleAndStatus("CUSTOMER", "ACTIVE");
        LocalDateTime today = LocalDate.now().atStartOfDay();
        LocalDateTime dayAgo = LocalDateTime.now().minusHours(24);
        LocalDateTime ninetyDaysAgo = LocalDate.now().minusDays(89).atStartOfDay();

        List<AdminUserDTO> recent = customerRepository
                .findTop10ByRoleOrderByCreatedAtDesc("CUSTOMER").stream()
                .map(this::toUserDTO)
                .toList();
        AccountRepository.BankSummaryProjection accounts = accountRepository.getBankSummary();
        List<TransactionDTO> recentFinancialTransactions = transactionRepository
                .findTop10ByTransactionTypeInOrderByTransactionDateDescTransactionIdDesc(
                        List.of("DEPOSIT", "WITHDRAW")).stream()
                .map(this::toTransactionDTO)
                .toList();
        List<TransactionDTO> recentAllTransactions = transactionRepository
                .findTop15ByOrderByTransactionDateDescTransactionIdDesc().stream()
                .map(this::toTransactionDTO)
                .toList();

        BigDecimal depositsToday = transactionRepository.sumAmountByTypeSince("DEPOSIT", today);
        BigDecimal withdrawalsToday = transactionRepository.sumAmountByTypeSince("WITHDRAW", today);
        BigDecimal transfersToday = transactionRepository.sumAmountByTypeSince("TRANSFER OUT", today);
        BigDecimal totalTransferVolume = transactionRepository.sumAmountByType("TRANSFER OUT");

        List<Transaction> recent90 = transactionRepository
                .findByTransactionDateAfterOrderByTransactionDateAsc(ninetyDaysAgo);
        long transactionsToday = recent90.stream()
                .filter(t -> t.getTransactionDate() != null && !t.getTransactionDate().isBefore(today))
                .count();

        Map<String, DailyAccumulator> byDay = new TreeMap<>();
        for (Transaction t : recent90) {
            if (t.getTransactionDate() == null) continue;
            String key = t.getTransactionDate().toLocalDate().toString();
            DailyAccumulator acc = byDay.computeIfAbsent(key, ignored -> new DailyAccumulator());
            acc.count++;
            String type = t.getTransactionType() == null ? "" : t.getTransactionType().toUpperCase(Locale.ROOT);
            if ("DEPOSIT".equals(type)) acc.deposits = acc.deposits.add(t.getAmountValue());
            else if ("WITHDRAW".equals(type)) acc.withdrawals = acc.withdrawals.add(t.getAmountValue());
            else if ("TRANSFER OUT".equals(type)) acc.transfers = acc.transfers.add(t.getAmountValue());
        }
        List<DailyActivityPointDTO> dailyActivity = new ArrayList<>();
        byDay.forEach((dateKey, acc) -> dailyActivity.add(
                new DailyActivityPointDTO(dateKey, acc.deposits, acc.withdrawals, acc.transfers, acc.count)));

        long pendingAccountRequests = accountRequestRepository.countByStatus("PENDING");
        List<AdminAuditDTO> recentAuditEvents = enrichAuditLogs(
                auditLogRepository.findTop25ByOrderByCreatedAtDesc().stream().limit(8).toList());

        return new AdminOverviewDTO(
                totalUsers,
                activeUsers,
                totalUsers - activeUsers,
                accounts.getTotal(),
                accounts.getActive(),
                accounts.getFrozen(),
                accounts.getClosed(),
                accounts.getTotalBalance(),
                transactionRepository.sumAmountByType("DEPOSIT"),
                transactionRepository.sumAmountByType("WITHDRAW"),
                transactionRepository.count(),
                pendingAccountRequests,
                depositsToday,
                withdrawalsToday,
                transactionsToday,
                securityEventRepository.countDistinctActors("LOGIN_SUCCESS", today),
                securityEventRepository.countByEventTypeAndCreatedAtAfter("LOGIN_FAILED", dayAgo),
                recent,
                recentFinancialTransactions,
                totalTransferVolume,
                transfersToday,
                dailyActivity,
                recentAllTransactions,
                recentAuditEvents);
    }

    @Transactional(readOnly = true)
    public List<AdminUserDTO> searchUsers(String query, String status) {
        String cleanQuery = query == null || query.isBlank() ? null : query.trim();
        String cleanStatus = status == null || status.isBlank() ? null : status.trim().toUpperCase();
        if (cleanStatus != null
                && !Set.of("PENDING", "ACTIVE", "DISABLED").contains(cleanStatus)) {
            throw new IllegalArgumentException("Invalid user status filter");
        }
        Long customerId = parseCustomerId(cleanQuery);
        return customerRepository.searchCustomers(cleanQuery, cleanStatus, customerId).stream()
                .map(this::toUserDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminAccountDTO> searchAccounts(String query, String status, String type) {
        String cleanQuery = query == null || query.isBlank() ? null : query.trim().toLowerCase(Locale.ROOT);
        String cleanStatus = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        String cleanType = type == null || type.isBlank() ? null : type.trim().toUpperCase(Locale.ROOT);

        Map<String, CustomerAccount> linksByAccount = new HashMap<>();
        customerAccountRepository.findAll().forEach(link -> linksByAccount.put(link.getAccountNumber(), link));

        Map<String, AccountPolicy> policiesByAccount = new HashMap<>();
        policyRepository.findAll().forEach(policy -> policiesByAccount.put(policy.getAccountNumber(), policy));

        return accountRepository.findAllByOrderByAccountNumberAsc().stream()
                .filter(account -> cleanStatus == null || cleanStatus.equals(account.getStatus()))
                .filter(account -> cleanType == null || cleanType.equals(account.getAccountType()))
                .map(account -> {
                    CustomerAccount link = linksByAccount.get(account.getAccountNumber());
                    CustomerIdentity owner = link != null ? link.getCustomer() : null;
                    AccountPolicy policy = policiesByAccount.get(account.getAccountNumber());
                    return new AdminAccountDTO(
                            account.getAccountNumber(),
                            account.getAccountType(),
                            account.getBalanceAmount(),
                            account.getStatus(),
                            owner != null ? owner.getId() : null,
                            owner != null ? owner.getFullName() : account.getName(),
                            owner != null ? owner.getEmail() : account.getEmail(),
                            policy != null ? policy.getOpenedAt() : (link != null ? link.getLinkedAt() : null),
                            bankSettingsService.effectiveMinBalance(account.getAccountNumber(), account.getAccountType()),
                            bankSettingsService.effectiveDailyWithdrawalLimit(account.getAccountNumber()),
                            bankSettingsService.effectiveDailyTransferLimit(account.getAccountNumber()),
                            policy != null ? policy.getMinBalanceOverride() : null,
                            policy != null ? policy.getDailyWithdrawalLimit() : null,
                            policy != null ? policy.getDailyTransferLimit() : null);
                })
                .filter(dto -> cleanQuery == null
                        || (dto.accountNumber() + " " + (dto.ownerName() == null ? "" : dto.ownerName())
                        + " " + (dto.ownerEmail() == null ? "" : dto.ownerEmail())
                        + " " + dto.accountType()).toLowerCase(Locale.ROOT).contains(cleanQuery))
                .toList();
    }

    @Transactional
    public AdminAccountDTO updateAccountLimits(Long adminId, String accountNumber, AccountLimitsUpdateDTO request) {
        BankUser account = accountRepository.findByIdForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        AccountPolicy policy = policyRepository.findById(accountNumber)
                .orElseGet(() -> new AccountPolicy(accountNumber));
        policy.setMinBalanceOverride(request.minBalanceOverride());
        policy.setDailyWithdrawalLimit(request.dailyWithdrawalLimit());
        policy.setDailyTransferLimit(request.dailyTransferLimit());
        policyRepository.saveAndFlush(policy);

        CustomerIdentity owner = customerAccountRepository.findById(accountNumber)
                .map(CustomerAccount::getCustomer)
                .orElse(null);
        audit(adminId, owner != null ? owner.getId() : null, "ACCOUNT_LIMITS_UPDATED",
                accountNumber + " limits updated · Reason: " + request.reason().trim());

        if (owner != null) {
            customerNotificationService.create(
                    owner.getId(),
                    "Account limits updated",
                    "Transaction limits for account " + accountNumber + " were updated by an administrator.",
                    "ACCOUNT_POLICY",
                    null,
                    accountNumber);
        }

        return new AdminAccountDTO(
                account.getAccountNumber(),
                account.getAccountType(),
                account.getBalanceAmount(),
                account.getStatus(),
                owner != null ? owner.getId() : null,
                owner != null ? owner.getFullName() : account.getName(),
                owner != null ? owner.getEmail() : account.getEmail(),
                policy.getOpenedAt(),
                bankSettingsService.effectiveMinBalance(accountNumber, account.getAccountType()),
                bankSettingsService.effectiveDailyWithdrawalLimit(accountNumber),
                bankSettingsService.effectiveDailyTransferLimit(accountNumber),
                policy.getMinBalanceOverride(),
                policy.getDailyWithdrawalLimit(),
                policy.getDailyTransferLimit());
    }

    @Transactional
    public TransactionDTO adjustBalance(Long adminId, String accountNumber, LedgerAdjustmentRequestDTO request) {
        BankUser account = accountRepository.findByIdForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if ("CLOSED".equals(account.getStatus())) {
            throw new InvalidTransactionException("Closed accounts cannot receive ledger adjustments");
        }
        BigDecimal amount = request.amount().setScale(2, RoundingMode.UNNECESSARY);
        String direction = request.direction().trim().toUpperCase(Locale.ROOT);
        BigDecimal current = account.getBalanceAmount();
        BigDecimal next = "CREDIT".equals(direction) ? current.add(amount) : current.subtract(amount);
        if (next.signum() < 0) {
            throw new InsufficientBalanceException(
                    "Debit adjustment exceeds current account balance of " + formatMoney(current));
        }

        account.setBalance(next);
        String txnId = TransactionIdGenerator.next();
        String txnType = "CREDIT".equals(direction) ? "LEDGER ADJUSTMENT CR" : "LEDGER ADJUSTMENT DR";
        String reason = request.reason().trim();
        Transaction adjustment = new Transaction(
                txnId, txnType, amount, next, "Admin adjustment: " + reason);
        adjustment.setAccountNumber(accountNumber);
        adjustment.setTransactionDate(LocalDateTime.now());
        transactionRepository.saveAndFlush(adjustment);

        Long ownerId = customerAccountRepository.findById(accountNumber)
                .map(link -> link.getCustomer().getId())
                .orElse(null);
        audit(adminId, ownerId, "LEDGER_ADJUSTMENT",
                direction + " " + formatMoney(amount) + " on " + accountNumber
                        + " (Ref: " + txnId + ") · Reason: " + reason);
        if (ownerId != null) {
            customerNotificationService.create(
                    ownerId,
                    "Ledger adjustment recorded",
                    ("CREDIT".equals(direction) ? "Credit" : "Debit") + " adjustment of "
                            + formatMoney(amount) + " applied to " + accountNumber + ". Reason: " + reason,
                    "ADJUSTMENT",
                    txnId,
                    accountNumber);
        }
        return toTransactionDTO(adjustment);
    }

    @Transactional(readOnly = true)
    public AdminUserDetailDTO getUserDetails(Long userId) {
        CustomerIdentity customer = findCustomer(userId);
        List<AccountDTO> accounts = customerAccountService.getAccounts(userId);
        List<String> accountNumbers = accounts.stream()
                .map(AccountDTO::getAccountNumber)
                .toList();
        List<TransactionDTO> transactions = accountNumbers.isEmpty()
                ? List.of()
                : transactionRepository
                        .findByAccountNumberInOrderByTransactionDateDescTransactionIdDesc(accountNumbers)
                        .stream()
                        .map(this::toTransactionDTO)
                        .toList();
        return new AdminUserDetailDTO(toUserDTO(customer), accounts, transactions);
    }

    @Transactional
    public AdminUserDTO updateCustomerDetails(Long adminId, Long userId,
                                              AdminCustomerUpdateDTO request) {
        CustomerIdentity customer = findCustomer(userId);
        String fullName = request.fullName().trim();
        String mobile = request.mobile().trim();
        if (customerRepository.existsByMobileAndIdNot(mobile, userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Another customer is already registered with this mobile number");
        }
        customer.setFullName(fullName);
        customer.setMobile(mobile);
        customerRepository.save(customer);

        customerAccountRepository.findByCustomer_IdOrderByLinkedAtDesc(userId).stream()
                .map(CustomerAccount::getAccountNumber)
                .map(accountRepository::findById)
                .flatMap(java.util.Optional::stream)
                .forEach(account -> {
                    account.setName(fullName);
                    account.setMobile(mobile);
                });
        audit(adminId, userId, "CUSTOMER_DETAILS_UPDATED",
                "Updated customer name and mobile for " + customer.getEmail());
        return toUserDTO(customer);
    }

    @Transactional
    public AdminUserDTO updateStatus(Long adminId, Long userId, UserStatusRequestDTO request) {
        CustomerIdentity customer = findCustomer(userId);
        String previousStatus = customer.getStatus();
        String nextStatus = request.getStatus().toUpperCase(Locale.ROOT);
        customer.setStatus(nextStatus);
        customerRepository.save(customer);
        String reason = request.getReason() == null ? "" : request.getReason().trim();
        String detail = previousStatus + " -> " + nextStatus
                + (reason.isEmpty() ? "" : " · Reason: " + reason);
        audit(adminId, userId, "USER_STATUS_CHANGED", detail);
        customerNotificationService.create(
                userId,
                "Profile status updated",
                "Your customer profile status was set to " + nextStatus
                        + (reason.isEmpty() ? "." : ". Note: " + reason),
                "PROFILE_STATUS",
                null,
                null);
        return toUserDTO(customer);
    }

    @Transactional
    public AccountDTO openAccount(Long adminId, Long userId, AccountOpeningRequestDTO request) {
        AccountDTO account = customerAccountService.openAccount(userId, request);
        audit(adminId, userId, "ACCOUNT_OPENED",
                account.getAccountNumber() + " (" + account.getAccountType() + ")");
        return account;
    }

    @Transactional
    public void linkVerifiedAccount(Long adminId, Long userId, String accountNumber) {
        customerAccountService.linkVerifiedAccount(userId, accountNumber);
        audit(adminId, userId, "LEGACY_ACCOUNT_LINKED", accountNumber);
    }

    @Transactional(readOnly = true)
    public List<SecurityEventDTO> recentSecurityEvents() {
        return securityEventRepository.findTop25ByOrderByCreatedAtDesc().stream()
                .map(this::toSecurityEventDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminAuditDTO> recentAuditEntries(String query, String action) {
        String cleanQuery = query == null || query.isBlank() ? null : query.trim().toLowerCase(Locale.ROOT);
        String cleanAction = action == null || action.isBlank() ? null : action.trim().toUpperCase(Locale.ROOT);
        List<AdminAuditDTO> enriched = enrichAuditLogs(auditLogRepository.findTop100ByOrderByCreatedAtDesc());
        return enriched.stream()
                .filter(entry -> cleanAction == null || cleanAction.equals(entry.action()))
                .filter(entry -> cleanQuery == null
                        || (entry.action() + " "
                        + (entry.details() == null ? "" : entry.details()) + " "
                        + (entry.adminName() == null ? "" : entry.adminName()) + " "
                        + (entry.adminEmail() == null ? "" : entry.adminEmail()) + " "
                        + (entry.targetName() == null ? "" : entry.targetName()) + " "
                        + (entry.targetEmail() == null ? "" : entry.targetEmail()))
                        .toLowerCase(Locale.ROOT).contains(cleanQuery))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AccountDTO> legacyUnlinkedAccounts() {
        Set<String> linkedAccounts = customerAccountRepository.findAll().stream()
                .map(CustomerAccount::getAccountNumber)
                .collect(Collectors.toSet());
        return accountRepository.findAllByOrderByAccountNumberAsc().stream()
                .filter(account -> !linkedAccounts.contains(account.getAccountNumber()))
                .map(this::toAccountDTO)
                .toList();
    }

    private List<AdminAuditDTO> enrichAuditLogs(List<AdminAuditLog> entries) {
        if (entries.isEmpty()) return List.of();
        Map<Long, CustomerIdentity> usersById = new LinkedHashMap<>();
        for (AdminAuditLog entry : entries) {
            if (entry.getAdminUserId() != null) usersById.putIfAbsent(entry.getAdminUserId(), null);
            if (entry.getTargetUserId() != null) usersById.putIfAbsent(entry.getTargetUserId(), null);
        }
        customerRepository.findAllById(usersById.keySet())
                .forEach(user -> usersById.put(user.getId(), user));
        return entries.stream().map(entry -> {
            CustomerIdentity actor = entry.getAdminUserId() != null ? usersById.get(entry.getAdminUserId()) : null;
            CustomerIdentity target = entry.getTargetUserId() != null ? usersById.get(entry.getTargetUserId()) : null;
            return new AdminAuditDTO(
                    entry.getId(),
                    entry.getAdminUserId(),
                    actor != null ? actor.getFullName() : null,
                    actor != null ? actor.getEmail() : null,
                    entry.getTargetUserId(),
                    target != null ? target.getFullName() : null,
                    target != null ? target.getEmail() : null,
                    entry.getAction(),
                    entry.getDetails(),
                    entry.getCreatedAt());
        }).toList();
    }

    private CustomerIdentity findCustomer(Long id) {
        return customerRepository.findById(id)
                .filter(customer -> "CUSTOMER".equals(customer.getRole()))
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    private Long parseCustomerId(String query) {
        if (query == null || !query.matches("\\d+")) return null;
        try {
            return Long.valueOf(query);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private AdminUserDTO toUserDTO(CustomerIdentity customer) {
        return new AdminUserDTO(
                customer.getId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getMobile(),
                customer.getStatus(),
                customer.getCreatedAt(),
                customer.getLastLoginAt(),
                customerAccountRepository.countByCustomer_Id(customer.getId()));
    }

    private TransactionDTO toTransactionDTO(Transaction transaction) {
        TransactionDTO dto = new TransactionDTO();
        dto.setTransactionId(transaction.getTransactionId());
        dto.setAccountNumber(transaction.getAccountNumber());
        dto.setTransactionType(transaction.getTransactionType());
        dto.setAmount(transaction.getAmount());
        dto.setBalanceAfter(transaction.getBalanceAfter());
        dto.setTransactionDate(transaction.getTransactionDate() == null
                ? null : transaction.getTransactionDate().toString());
        dto.setDescription(transaction.getDescription());
        return dto;
    }

    private AccountDTO toAccountDTO(BankUser account) {
        AccountDTO dto = new AccountDTO();
        dto.setName(account.getName());
        dto.setMobile(account.getMobile());
        dto.setEmail(account.getEmail());
        dto.setAddress(account.getAddress());
        dto.setAccountNumber(account.getAccountNumber());
        dto.setAccountType(account.getAccountType());
        dto.setBalance(account.getBalance());
        dto.setStatus(account.getStatus());
        return dto;
    }

    private SecurityEventDTO toSecurityEventDTO(SecurityEvent event) {
        return new SecurityEventDTO(
                event.getId(), event.getEventType(), event.getEmail(),
                event.getActorUserId(), event.getClientIp(), event.getDetails(),
                event.getCreatedAt());
    }

    private void audit(Long adminId, Long targetId, String action, String details) {
        String safeDetails = details == null ? "" : (details.length() <= 255 ? details : details.substring(0, 255));
        auditLogRepository.save(new AdminAuditLog(adminId, targetId, action, safeDetails));
    }

    private String formatMoney(BigDecimal value) {
        return NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(value);
    }

    private static class DailyAccumulator {
        BigDecimal deposits = BigDecimal.ZERO;
        BigDecimal withdrawals = BigDecimal.ZERO;
        BigDecimal transfers = BigDecimal.ZERO;
        long count = 0;
    }
}
