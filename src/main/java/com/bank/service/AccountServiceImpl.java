package com.bank.service;

import com.bank.dto.AccountDTO;
import com.bank.dto.BankSummaryDTO;
import com.bank.dto.DepositRequestDTO;
import com.bank.dto.WithdrawRequestDTO;
import com.bank.exception.InsufficientBalanceException;
import com.bank.exception.InvalidTransactionException;
import com.bank.exception.ResourceNotFoundException;
import com.bank.model.BankSettings;
import com.bank.model.BankUser;
import com.bank.model.FinancialOperation;
import com.bank.model.Transaction;
import com.bank.repository.AccountRepository;
import com.bank.repository.CustomerAccountRepository;
import com.bank.repository.FinancialOperationRepository;
import com.bank.repository.TransactionRepository;
import com.bank.util.TransactionIdGenerator;
import com.bank.util.Verification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final CustomerAccountRepository customerAccountRepository;
    private final TransactionRepository transactionRepository;
    private final FinancialOperationRepository financialOperationRepository;
    private final BankSettingsService bankSettingsService;
    private final CustomerNotificationService notificationService;
    private final RateLimitService rateLimitService;

    public AccountServiceImpl(AccountRepository accountRepository,
                              CustomerAccountRepository customerAccountRepository,
                              TransactionRepository transactionRepository,
                              FinancialOperationRepository financialOperationRepository,
                              BankSettingsService bankSettingsService,
                              CustomerNotificationService notificationService,
                              RateLimitService rateLimitService) {
        this.accountRepository = accountRepository;
        this.customerAccountRepository = customerAccountRepository;
        this.transactionRepository = transactionRepository;
        this.financialOperationRepository = financialOperationRepository;
        this.bankSettingsService = bankSettingsService;
        this.notificationService = notificationService;
        this.rateLimitService = rateLimitService;
    }

    @Override
    public AccountDTO createAccount(AccountDTO dto) {
        validateCreate(dto);

        String accountNumber = dto.getAccountNumber().trim();
        if (accountRepository.existsById(accountNumber)) {
            throw new InvalidTransactionException(
                    "Account number " + accountNumber + " already exists");
        }

        BankUser user = new BankUser(
                dto.getName().trim(),
                dto.getMobile().trim(),
                dto.getEmail() != null ? dto.getEmail().trim() : null,
                dto.getAddress(),
                accountNumber,
                dto.getAccountType().trim().toUpperCase(),
                dto.getBalance() != null ? dto.getBalance() : 0.0,
                dto.getPin()
        );

        accountRepository.save(user);

        String txnId = TransactionIdGenerator.next();
        transactionRepository.save(createTransaction(
                txnId, user.getAccountNumber(), "ACCOUNT OPEN",
                user.getBalanceAmount(), user.getBalanceAmount(), "Opening balance"));

        return toDTO(accountRepository.findById(user.getAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found after create")));
    }

    @Override
    public AccountDTO getAccountByNumber(String accountNumber) {
        BankUser user = accountRepository.findById(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found: " + accountNumber));
        return toDTO(user);
    }

    @Override
    public AccountDTO checkBalance(String accountNumber) {
        BankUser user = accountRepository.findByAccountNumberAndStatus(accountNumber, "ACTIVE")
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found or not active: " + accountNumber));
        return toDTO(user);
    }

    @Override
    public List<AccountDTO> getAllAccounts() {
        return accountRepository.findAllByOrderByAccountNumberAsc().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public AccountDTO deposit(Long customerId, String idempotencyKey, DepositRequestDTO request) {
        rateLimitService.check("txn:" + customerId, 40, Duration.ofMinutes(1));
        BankSettings settings = bankSettingsService.getSettings();
        BigDecimal amount = validateTransactionAmount(request.getAmount(), settings.getMaxDepositAmount(), "deposit");
        String accountNumber = request.getAccountNumber().trim();
        requireOwnership(customerId, accountNumber);
        AccountDTO replay = replayFinancialOperation(
                customerId, idempotencyKey, "DEPOSIT", accountNumber, amount);
        if (replay != null) {
            return replay;
        }

        BankUser user = lockActiveAccount(accountNumber);
        replay = replayFinancialOperation(customerId, idempotencyKey, "DEPOSIT", accountNumber, amount);
        if (replay != null) {
            return replay;
        }

        BigDecimal newBalance = user.getBalanceAmount().add(amount);
        user.setBalance(newBalance);
        String transactionId = TransactionIdGenerator.next();
        LocalDateTime now = LocalDateTime.now();
        String description = cleanNote(request.getRemarks(), "Simulated cash deposit");
        Transaction txn = createTransaction(
                transactionId, accountNumber, "DEPOSIT", amount, newBalance, description);
        txn.setTransactionDate(now);
        transactionRepository.saveAndFlush(txn);
        financialOperationRepository.saveAndFlush(new FinancialOperation(
                idempotencyKey.trim(), customerId, "DEPOSIT", accountNumber, amount, transactionId));

        notificationService.create(
                customerId,
                "Deposit credited",
                formatMoney(amount) + " was deposited to account ending in " + last4(accountNumber)
                        + ". Ref: " + transactionId,
                "DEPOSIT",
                transactionId,
                accountNumber);

        AccountDTO dto = toDTO(user);
        dto.setLastTransactionId(transactionId);
        dto.setLastTransactionDate(now.toString());
        return dto;
    }

    @Override
    public AccountDTO withdraw(Long customerId, String idempotencyKey, WithdrawRequestDTO request) {
        rateLimitService.check("txn:" + customerId, 40, Duration.ofMinutes(1));
        BankSettings settings = bankSettingsService.getSettings();
        BigDecimal amount = validateTransactionAmount(request.getAmount(), settings.getMaxWithdrawalAmount(), "withdrawal");
        String accountNumber = request.getAccountNumber().trim();
        requireOwnership(customerId, accountNumber);
        AccountDTO replay = replayFinancialOperation(
                customerId, idempotencyKey, "WITHDRAW", accountNumber, amount);
        if (replay != null) {
            return replay;
        }

        BankUser user = lockActiveAccount(accountNumber);
        replay = replayFinancialOperation(customerId, idempotencyKey, "WITHDRAW", accountNumber, amount);
        if (replay != null) {
            return replay;
        }

        BigDecimal balance = user.getBalanceAmount();
        if (amount.compareTo(balance) > 0) {
            throw new InsufficientBalanceException(
                    "Insufficient balance. Please enter an amount within your available balance.");
        }

        BigDecimal minBalance = bankSettingsService.effectiveMinBalance(accountNumber, user.getAccountType());
        BigDecimal newBalance = balance.subtract(amount);
        if (newBalance.compareTo(minBalance) < 0) {
            throw new InvalidTransactionException(
                    "This withdrawal would drop your balance below the required minimum balance of "
                            + formatMoney(minBalance) + ".");
        }

        BigDecimal dailyLimit = bankSettingsService.effectiveDailyWithdrawalLimit(accountNumber);
        BigDecimal withdrawnToday = transactionRepository.sumAmountByAccountAndTypeSince(
                accountNumber, "WITHDRAW", LocalDate.now().atStartOfDay());
        if (withdrawnToday.add(amount).compareTo(dailyLimit) > 0) {
            throw new InvalidTransactionException(
                    "Daily withdrawal limit of " + formatMoney(dailyLimit)
                            + " exceeded. Withdrawn today: " + formatMoney(withdrawnToday) + ".");
        }

        user.setBalance(newBalance);
        String transactionId = TransactionIdGenerator.next();
        LocalDateTime now = LocalDateTime.now();
        String description = cleanNote(request.getRemarks(), "Simulated withdrawal");
        Transaction txn = createTransaction(
                transactionId, accountNumber, "WITHDRAW", amount, newBalance, description);
        txn.setTransactionDate(now);
        transactionRepository.saveAndFlush(txn);
        financialOperationRepository.saveAndFlush(new FinancialOperation(
                idempotencyKey.trim(), customerId, "WITHDRAW", accountNumber, amount, transactionId));

        notificationService.create(
                customerId,
                "Withdrawal processed",
                formatMoney(amount) + " was withdrawn from account ending in " + last4(accountNumber)
                        + ". Ref: " + transactionId,
                "WITHDRAW",
                transactionId,
                accountNumber);

        AccountDTO dto = toDTO(user);
        dto.setLastTransactionId(transactionId);
        dto.setLastTransactionDate(now.toString());
        return dto;
    }

    private BigDecimal validateTransactionAmount(BigDecimal amount, BigDecimal maxAmount, String label) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2) {
            throw new InvalidTransactionException(
                    "Please enter an amount greater than ₹0.00 with at most two decimal places.");
        }
        if (amount.compareTo(maxAmount) > 0) {
            throw new InvalidTransactionException(
                    "Maximum single " + label + " limit is " + formatMoney(maxAmount) + ".");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private void requireOwnership(Long customerId, String accountNumber) {
        if (!customerAccountRepository.existsByCustomer_IdAndAccountNumber(customerId, accountNumber)) {
            throw new ResourceNotFoundException("Account not found");
        }
    }

    private BankUser lockActiveAccount(String accountNumber) {
        return accountRepository.findByAccountNumberAndStatusForUpdate(accountNumber, "ACTIVE")
                .orElseThrow(() -> {
                    BankUser account = accountRepository.findById(accountNumber)
                            .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
                    if ("FROZEN".equals(account.getStatus())) {
                        return new InvalidTransactionException(
                                "Your account is currently frozen. Please contact the bank administrator.");
                    }
                    return new InvalidTransactionException(
                            "Only active accounts can perform financial transactions.");
                });
    }

    private AccountDTO replayFinancialOperation(Long customerId, String idempotencyKey,
                                                String operationType, String accountNumber,
                                                BigDecimal amount) {
        if (idempotencyKey == null || !idempotencyKey.trim().matches("[A-Za-z0-9._:-]{1,64}")) {
            throw new InvalidTransactionException("A valid idempotency key is required");
        }
        FinancialOperation previous = financialOperationRepository.findById(idempotencyKey.trim())
                .orElse(null);
        if (previous == null) {
            return null;
        }
        if (!previous.getCustomerId().equals(customerId)
                || !previous.getOperationType().equals(operationType)
                || !previous.getAccountNumber().equals(accountNumber)
                || previous.getAmount().compareTo(amount) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This idempotency key was already used for a different transaction");
        }
        AccountDTO dto = accountRepository.findById(accountNumber)
                .map(this::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        dto.setLastTransactionId(previous.getTransactionId());
        if (previous.getCreatedAt() != null) {
            dto.setLastTransactionDate(previous.getCreatedAt().toString());
        }
        return dto;
    }

    @Override
    public AccountDTO updateCustomer(String accountNumber, String name, String mobile) {
        if (!Verification.validName(name)) {
            throw new InvalidTransactionException("Invalid name");
        }
        if (!Verification.validMobile(mobile)) {
            throw new InvalidTransactionException("Invalid mobile (must be 10 digits)");
        }
        BankUser user = accountRepository.findById(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));

        user.setName(name.trim());
        user.setMobile(mobile.trim());
        return toDTO(accountRepository.save(user));
    }

    @Override
    public void closeAccount(String accountNumber) {
        BankUser user = accountRepository.findByIdForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));

        if (user.getBalanceAmount().signum() != 0) {
            throw new InvalidTransactionException(
                    "Transfer or withdraw the remaining balance before closing this account");
        }
        user.setStatus("CLOSED");
    }

    @Override
    public BankSummaryDTO bankSummary() {
        AccountRepository.BankSummaryProjection summary = accountRepository.getBankSummary();
        int total = Math.toIntExact(summary.getTotal());
        int active = Math.toIntExact(summary.getActive());
        return new BankSummaryDTO(
                total, active, total - active, summary.getTotalBalance().doubleValue());
    }

    private void validateCreate(AccountDTO dto) {
        if (!Verification.validName(dto.getName())) {
            throw new InvalidTransactionException("Invalid name (letters and spaces only)");
        }
        if (!Verification.validMobile(dto.getMobile())) {
            throw new InvalidTransactionException("Invalid mobile (must be 10 digits)");
        }
        if (dto.getEmail() != null && !dto.getEmail().isBlank()
                && !Verification.validEmail(dto.getEmail())) {
            throw new InvalidTransactionException("Invalid email");
        }
        if (!Verification.validAccountType(dto.getAccountType())) {
            throw new InvalidTransactionException("Account type must be SAVINGS, CURRENT, or SALARY");
        }
        if (!Verification.validPin(dto.getPin())) {
            throw new InvalidTransactionException("PIN must be exactly 4 digits");
        }
        if (dto.getBalance() != null && dto.getBalance() < 0) {
            throw new InvalidTransactionException("Opening balance cannot be negative");
        }
    }

    private AccountDTO toDTO(BankUser user) {
        AccountDTO dto = new AccountDTO();
        dto.setName(user.getName());
        dto.setMobile(user.getMobile());
        dto.setEmail(user.getEmail());
        dto.setAddress(user.getAddress());
        dto.setAccountNumber(user.getAccountNumber());
        dto.setAccountType(user.getAccountType());
        dto.setBalance(user.getBalance());
        dto.setStatus(user.getStatus());
        dto.setMinimumBalance(bankSettingsService
                .effectiveMinBalance(user.getAccountNumber(), user.getAccountType())
                .doubleValue());
        dto.setDailyWithdrawalLimit(bankSettingsService
                .effectiveDailyWithdrawalLimit(user.getAccountNumber())
                .doubleValue());
        dto.setDailyTransferLimit(bankSettingsService
                .effectiveDailyTransferLimit(user.getAccountNumber())
                .doubleValue());
        return dto;
    }

    private Transaction createTransaction(String id, String accountNumber, String type,
                                          BigDecimal amount, BigDecimal balanceAfter, String description) {
        Transaction transaction = new Transaction(id, type, amount, balanceAfter, description);
        transaction.setAccountNumber(accountNumber);
        transaction.setTransactionDate(LocalDateTime.now());
        return transaction;
    }

    private String cleanNote(String value, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String trimmed = value.trim();
        return trimmed.length() <= 255 ? trimmed : trimmed.substring(0, 255);
    }

    private String last4(String accountNumber) {
        return accountNumber.length() <= 4 ? accountNumber : accountNumber.substring(accountNumber.length() - 4);
    }

    private String formatMoney(BigDecimal value) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        return nf.format(value);
    }
}
