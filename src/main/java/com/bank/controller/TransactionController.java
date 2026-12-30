package com.bank.controller;

import com.bank.dto.PagedTransactionsDTO;
import com.bank.dto.RecipientLookupDTO;
import com.bank.dto.TransactionDTO;
import com.bank.dto.TransactionReceiptDTO;
import com.bank.dto.TransferRequestDTO;
import com.bank.security.CustomerPrincipal;
import com.bank.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping("/account/{accountNumber}")
    public ResponseEntity<List<TransactionDTO>> getByAccount(
            @PathVariable String accountNumber,
            @AuthenticationPrincipal CustomerPrincipal principal) {
        return ResponseEntity.ok(
                transactionService.getTransactionsByAccountNumber(principal.getId(), accountNumber));
    }

    @GetMapping
    public ResponseEntity<List<TransactionDTO>> getAll(
            @AuthenticationPrincipal CustomerPrincipal principal) {
        List<TransactionDTO> transactions = "ADMIN".equals(principal.getRole())
                ? transactionService.getAllTransactions()
                : transactionService.getTransactionsForCustomer(principal.getId());
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/search")
    public PagedTransactionsDTO search(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return transactionService.searchTransactions(
                principal, query, type, accountNumber, fromDate, toDate, page, size);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportCsv(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        String csv = transactionService.exportCsv(principal, query, type, accountNumber, fromDate, toDate);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"thulasi-savings-statement.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/recipient-lookup")
    public RecipientLookupDTO lookupRecipient(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestParam String accountNumber) {
        return transactionService.lookupRecipient(principal.getId(), accountNumber);
    }

    @GetMapping("/{transactionId}/receipt")
    public TransactionReceiptDTO receipt(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable String transactionId) {
        return transactionService.getReceipt(principal, transactionId);
    }

    @PostMapping("/transfer")
    public ResponseEntity<List<TransactionDTO>> transfer(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TransferRequestDTO transferRequest) {
        return ResponseEntity.ok(transactionService.transferFunds(
                principal.getId(), idempotencyKey, transferRequest));
    }
}
