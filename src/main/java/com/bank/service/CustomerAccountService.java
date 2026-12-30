package com.bank.service;

import com.bank.dto.AccountDTO;
import com.bank.dto.AccountOpeningRequestDTO;
import com.bank.exception.InvalidTransactionException;
import com.bank.exception.ResourceNotFoundException;
import com.bank.model.AccountPolicy;
import com.bank.model.BankUser;
import com.bank.model.CustomerAccount;
import com.bank.model.CustomerIdentity;
import com.bank.model.Transaction;
import com.bank.repository.AccountPolicyRepository;
import com.bank.repository.AccountRepository;
import com.bank.repository.CustomerAccountRepository;
import com.bank.repository.CustomerIdentityRepository;
import com.bank.repository.TransactionRepository;
import com.bank.util.TransactionIdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CustomerAccountService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accountRepository;
    private final AccountPolicyRepository policyRepository;
    private final CustomerAccountRepository customerAccountRepository;
    private final CustomerIdentityRepository customerRepository;
    private final TransactionRepository transactionRepository;
    private final BankSettingsService bankSettingsService;
    private final CustomerNotificationService notificationService;

    public CustomerAccountService(AccountRepository accountRepository,
                                  AccountPolicyRepository policyRepository,
                                  CustomerAccountRepository customerAccountRepository,
                                  CustomerIdentityRepository customerRepository,
                                  TransactionRepository transactionRepository,
                                  BankSettingsService bankSettingsService,
                                  CustomerNotificationService notificationService) {
        this.accountRepository = accountRepository;
        this.policyRepository = policyRepository;
        this.customerAccountRepository = customerAccountRepository;
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
        this.bankSettingsService = bankSettingsService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<AccountDTO> getAccounts(Long customerId) {
        return customerAccountRepository.findByCustomer_IdOrderByLinkedAtDesc(customerId).stream()
                .map(CustomerAccount::getAccountNumber)
                .map(accountRepository::findById)
                .flatMap(java.util.Optional::stream)
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountDTO getOwnedAccount(Long customerId, String accountNumber) {
        requireOwnership(customerId, accountNumber);
        return accountRepository.findById(accountNumber)
                .map(this::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
    }

    @Transactional(readOnly = true)
    public void requireOwnership(Long customerId, String accountNumber) {
        if (!customerAccountRepository.existsByCustomer_IdAndAccountNumber(customerId, accountNumber)) {
            throw new ResourceNotFoundException("Account not found");
        }
    }

    @Transactional
    public AccountDTO openAccount(Long customerId, AccountOpeningRequestDTO request) {
        CustomerIdentity customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        String accountType = request.getAccountType().trim().toUpperCase();
        if (!bankSettingsService.isAccountTypeSupported(accountType)) {
            throw new InvalidTransactionException(
                    accountType + " accounts are currently disabled by bank policy");
        }
        BigDecimal deposit = request.getOpeningDeposit();
        if (deposit.signum() < 0 || deposit.scale() > 2) {
            throw new InvalidTransactionException(
                    "Opening deposit must be zero or more and use no more than two decimal places");
        }

        String accountNumber = generateAccountNumber();
        LocalDateTime openedAt = LocalDateTime.now();
        BankUser account = new BankUser(
                customer.getFullName(),
                customer.getMobile(),
                customer.getEmail(),
                "",
                accountNumber,
                accountType,
                deposit,
                UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        accountRepository.saveAndFlush(account);

        AccountPolicy policy = new AccountPolicy(accountNumber);
        policy.setOpenedAt(openedAt);
        policyRepository.saveAndFlush(policy);

        customerAccountRepository.save(new CustomerAccount(accountNumber, customer));

        String txnId = TransactionIdGenerator.next();
        Transaction opening = new Transaction(
                txnId, "ACCOUNT OPEN", deposit,
                deposit, "Account opened (" + accountType + ")");
        opening.setAccountNumber(accountNumber);
        opening.setTransactionDate(openedAt);
        transactionRepository.save(opening);

        if ("PENDING".equals(customer.getStatus())) {
            customer.setStatus("ACTIVE");
        }

        notificationService.create(
                customerId,
                "New account opened",
                "Your " + accountType.toLowerCase() + " account ending in "
                        + accountNumber.substring(Math.max(0, accountNumber.length() - 4))
                        + " is now active.",
                "ACCOUNT_OPENED",
                txnId,
                accountNumber);

        return toDTO(account);
    }

    @Transactional
    public void linkVerifiedAccount(Long customerId, String accountNumber) {
        CustomerIdentity customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        if (!accountRepository.existsById(accountNumber)) {
            throw new ResourceNotFoundException("Account not found");
        }
        if (customerAccountRepository.existsById(accountNumber)) {
            throw new InvalidTransactionException("This account is already linked");
        }
        customerAccountRepository.save(new CustomerAccount(accountNumber, customer));
        if (!policyRepository.existsById(accountNumber)) {
            policyRepository.save(new AccountPolicy(accountNumber));
        }
    }

    private String generateAccountNumber() {
        for (int attempt = 0; attempt < 20; attempt++) {
            String accountNumber = "NVB" + (10000000 + RANDOM.nextInt(90000000));
            if (!accountRepository.existsById(accountNumber)) {
                return accountNumber;
            }
        }
        throw new IllegalStateException("Could not allocate a unique account number");
    }

    private AccountDTO toDTO(BankUser account) {
        AccountDTO dto = new AccountDTO();
        dto.setName(account.getName());
        dto.setMobile(account.getMobile());
        dto.setEmail(account.getEmail());
        dto.setAddress(account.getAddress());
        dto.setAccountNumber(account.getAccountNumber());
        dto.setAccountType(account.getAccountType());
        dto.setBalance(account.getBalance());
        dto.setStatus(account.getStatus());

        AccountPolicy policy = policyRepository.findById(account.getAccountNumber()).orElse(null);
        if (policy != null && policy.getOpenedAt() != null) {
            dto.setOpenedAt(policy.getOpenedAt().toString());
        } else {
            customerAccountRepository.findById(account.getAccountNumber())
                    .map(CustomerAccount::getLinkedAt)
                    .ifPresent(dt -> dto.setOpenedAt(dt.toString()));
        }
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
    }
}
