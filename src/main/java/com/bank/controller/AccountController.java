package com.bank.controller;

import com.bank.dto.BankSummaryDTO;
import com.bank.dto.DepositRequestDTO;
import com.bank.dto.WithdrawRequestDTO;
import com.bank.dto.AccountDTO;
import com.bank.service.AccountService;
import com.bank.service.AccountRequestService;
import com.bank.service.CustomerAccountService;
import com.bank.security.CustomerPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final AccountRequestService accountRequestService;
    private final CustomerAccountService customerAccountService;

    public AccountController(AccountService accountService,
                             AccountRequestService accountRequestService,
                             CustomerAccountService customerAccountService) {
        this.accountService = accountService;
        this.accountRequestService = accountRequestService;
        this.customerAccountService = customerAccountService;
    }

    /** Customers can only retrieve accounts explicitly linked to their identity. */
    @GetMapping("/{accountNumber}")
    public ResponseEntity<AccountDTO> getAccount(
            @PathVariable String accountNumber,
            @AuthenticationPrincipal CustomerPrincipal principal) {
        if ("ADMIN".equals(principal.getRole())) {
            return ResponseEntity.ok(accountService.getAccountByNumber(accountNumber));
        }
        return ResponseEntity.ok(customerAccountService.getOwnedAccount(
                principal.getId(), accountNumber));
    }

    /** Balance reads follow the same ownership rule as account details. */
    @GetMapping("/{accountNumber}/balance")
    public ResponseEntity<AccountDTO> checkBalance(
            @PathVariable String accountNumber,
            @AuthenticationPrincipal CustomerPrincipal principal) {
        if ("ADMIN".equals(principal.getRole())) {
            return ResponseEntity.ok(accountService.checkBalance(accountNumber));
        }
        return ResponseEntity.ok(customerAccountService.getOwnedAccount(
                principal.getId(), accountNumber));
    }

    @GetMapping
    public ResponseEntity<List<AccountDTO>> getAllAccounts(
            @AuthenticationPrincipal CustomerPrincipal principal) {
        if ("ADMIN".equals(principal.getRole())) {
            return ResponseEntity.ok(accountService.getAllAccounts());
        }
        return ResponseEntity.ok(customerAccountService.getAccounts(principal.getId()));
    }

    /** Deposit */
    @PostMapping("/deposit")
    public ResponseEntity<AccountDTO> deposit(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody DepositRequestDTO request) {
        requireCustomer(principal);
        return ResponseEntity.ok(accountService.deposit(principal.getId(), idempotencyKey, request));
    }

    /** Withdraw */
    @PostMapping("/withdraw")
    public ResponseEntity<AccountDTO> withdraw(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody WithdrawRequestDTO request) {
        requireCustomer(principal);
        return ResponseEntity.ok(accountService.withdraw(principal.getId(), idempotencyKey, request));
    }

    @DeleteMapping("/{accountNumber}")
    public ResponseEntity<Void> closeAccount(
            @PathVariable String accountNumber,
            @AuthenticationPrincipal CustomerPrincipal principal) {
        if (!"ADMIN".equals(principal.getRole())) {
            throw new AccessDeniedException("Administrator access required");
        }
        accountRequestService.adminClose(principal.getId(), accountNumber);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/bank/summary")
    public ResponseEntity<BankSummaryDTO> bankSummary() {
        return ResponseEntity.ok(accountService.bankSummary());
    }

    private void requireCustomer(CustomerPrincipal principal) {
        if (!"CUSTOMER".equals(principal.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customer access required");
        }
    }
}
