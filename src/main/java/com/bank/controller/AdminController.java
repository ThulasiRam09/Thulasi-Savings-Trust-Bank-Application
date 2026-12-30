package com.bank.controller;

import com.bank.dto.AccountDTO;
import com.bank.dto.AccountLimitsUpdateDTO;
import com.bank.dto.AccountOpeningRequestDTO;
import com.bank.dto.AccountRequestReviewDTO;
import com.bank.dto.AccountRequestViewDTO;
import com.bank.dto.AccountStatusRequestDTO;
import com.bank.dto.AdminAccountDTO;
import com.bank.dto.AdminAuditDTO;
import com.bank.dto.AdminCustomerUpdateDTO;
import com.bank.dto.AdminOverviewDTO;
import com.bank.dto.AdminUserDTO;
import com.bank.dto.AdminUserDetailDTO;
import com.bank.dto.ApproveAccountRequestDTO;
import com.bank.dto.BankSettingsDTO;
import com.bank.dto.DepositRequestViewDTO;
import com.bank.dto.LedgerAdjustmentRequestDTO;
import com.bank.dto.PagedTransactionsDTO;
import com.bank.dto.SecurityEventDTO;
import com.bank.dto.TransactionDTO;
import com.bank.dto.UserStatusRequestDTO;
import com.bank.security.CustomerPrincipal;
import com.bank.service.AccountRequestService;
import com.bank.service.AdminNotificationService;
import com.bank.service.AdminService;
import com.bank.service.BankSettingsService;
import com.bank.service.DepositRequestService;
import com.bank.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final DepositRequestService depositRequestService;
    private final AccountRequestService accountRequestService;
    private final AdminNotificationService notificationService;
    private final TransactionService transactionService;
    private final BankSettingsService bankSettingsService;

    public AdminController(AdminService adminService,
                           DepositRequestService depositRequestService,
                           AccountRequestService accountRequestService,
                           AdminNotificationService notificationService,
                           TransactionService transactionService,
                           BankSettingsService bankSettingsService) {
        this.adminService = adminService;
        this.depositRequestService = depositRequestService;
        this.accountRequestService = accountRequestService;
        this.notificationService = notificationService;
        this.transactionService = transactionService;
        this.bankSettingsService = bankSettingsService;
    }

    @GetMapping("/overview")
    public AdminOverviewDTO overview() {
        return adminService.overview();
    }

    @GetMapping("/users")
    public List<AdminUserDTO> users(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status) {
        return adminService.searchUsers(query, status);
    }

    @GetMapping("/users/{userId}")
    public AdminUserDetailDTO userDetails(@PathVariable Long userId) {
        return adminService.getUserDetails(userId);
    }

    @PatchMapping("/users/{userId}")
    public AdminUserDTO updateCustomerDetails(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable Long userId,
            @Valid @RequestBody AdminCustomerUpdateDTO request) {
        return adminService.updateCustomerDetails(admin.getId(), userId, request);
    }

    @PatchMapping("/users/{userId}/status")
    public AdminUserDTO updateStatus(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable Long userId,
            @Valid @RequestBody UserStatusRequestDTO request) {
        return adminService.updateStatus(admin.getId(), userId, request);
    }

    @GetMapping("/accounts")
    public List<AdminAccountDTO> accounts(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type) {
        return adminService.searchAccounts(query, status, type);
    }

    @PatchMapping("/accounts/{accountNumber}/limits")
    public AdminAccountDTO updateAccountLimits(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable String accountNumber,
            @Valid @RequestBody AccountLimitsUpdateDTO request) {
        return adminService.updateAccountLimits(admin.getId(), accountNumber, request);
    }

    @PostMapping("/accounts/{accountNumber}/adjust")
    public ResponseEntity<TransactionDTO> adjustBalance(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable String accountNumber,
            @Valid @RequestBody LedgerAdjustmentRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.adjustBalance(admin.getId(), accountNumber, request));
    }

    @PostMapping("/users/{userId}/accounts")
    public ResponseEntity<AccountDTO> openAccount(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable Long userId,
            @Valid @RequestBody AccountOpeningRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.openAccount(admin.getId(), userId, request));
    }

    @PostMapping("/users/{userId}/accounts/{accountNumber}/link")
    public ResponseEntity<Void> linkVerifiedAccount(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable Long userId,
            @PathVariable String accountNumber) {
        adminService.linkVerifiedAccount(admin.getId(), userId, accountNumber);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/accounts/{accountNumber}/status")
    public ResponseEntity<Void> updateAccountStatus(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable String accountNumber,
            @Valid @RequestBody AccountStatusRequestDTO request) {
        accountRequestService.adminSetStatus(
                admin.getId(), accountNumber, request.requestedStatus(), request.reason());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/accounts/{accountNumber}")
    public ResponseEntity<Void> closeAccount(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable String accountNumber) {
        accountRequestService.adminClose(admin.getId(), accountNumber);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/transactions")
    public PagedTransactionsDTO transactions(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return transactionService.searchTransactions(
                admin, query, type, accountNumber, fromDate, toDate, page, size);
    }

    @GetMapping("/transactions/export")
    public ResponseEntity<byte[]> exportTransactions(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        String csv = transactionService.exportCsv(
                admin, query, type, accountNumber, fromDate, toDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"thulasi-savings-admin-ledger.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/settings")
    public BankSettingsDTO getSettings() {
        return bankSettingsService.adminSettings();
    }

    @PutMapping("/settings")
    public BankSettingsDTO updateSettings(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @Valid @RequestBody BankSettingsDTO request) {
        return bankSettingsService.updateSettings(admin.getId(), request);
    }

    @GetMapping("/legacy-accounts")
    public List<AccountDTO> legacyUnlinkedAccounts() {
        return adminService.legacyUnlinkedAccounts();
    }

    @GetMapping("/security-events")
    public List<SecurityEventDTO> securityEvents() {
        return adminService.recentSecurityEvents();
    }

    @GetMapping("/audit-log")
    public List<AdminAuditDTO> auditLog(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String action) {
        return adminService.recentAuditEntries(query, action);
    }

    @GetMapping("/notifications")
    public Map<String, Object> notifications() {
        return notificationService.center();
    }

    @PostMapping("/notifications/{notificationId}/read")
    public ResponseEntity<Void> markNotificationRead(@PathVariable Long notificationId) {
        notificationService.markRead(notificationId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Void> markAllNotificationsRead() {
        notificationService.markAllRead();
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/notifications/{notificationId}")
    public ResponseEntity<Void> deleteNotification(@PathVariable Long notificationId) {
        notificationService.delete(notificationId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/deposit-requests")
    public List<DepositRequestViewDTO> depositRequests() {
        return depositRequestService.allRequests();
    }

    @GetMapping("/account-requests")
    public List<AccountRequestViewDTO> accountRequests() {
        return accountRequestService.allRequests();
    }

    @PostMapping("/account-requests/{requestId}/approve")
    public AccountRequestViewDTO approveAccountRequest(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable Long requestId,
            @Valid @RequestBody ApproveAccountRequestDTO request) {
        if (request.reason() == null || request.reason().isBlank()) {
            throw new IllegalArgumentException("A review note is required");
        }
        return accountRequestService.approve(
                admin.getId(), requestId, request.openingDeposit(), request.reason());
    }

    @PostMapping("/account-requests/{requestId}/reject")
    public AccountRequestViewDTO rejectAccountRequest(
            @AuthenticationPrincipal CustomerPrincipal admin,
            @PathVariable Long requestId,
            @Valid @RequestBody AccountRequestReviewDTO request) {
        return accountRequestService.reject(admin.getId(), requestId, request);
    }
}
