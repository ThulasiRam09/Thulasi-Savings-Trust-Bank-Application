package com.bank.controller;

import com.bank.dto.AccountRequestViewDTO;
import com.bank.dto.AccountStatusRequestDTO;
import com.bank.dto.CreateAccountRequestDTO;
import com.bank.security.CustomerPrincipal;
import com.bank.service.AccountRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/account-requests")
public class AccountRequestController {

    private final AccountRequestService accountRequestService;

    public AccountRequestController(AccountRequestService accountRequestService) {
        this.accountRequestService = accountRequestService;
    }

    @GetMapping
    public List<AccountRequestViewDTO> ownRequests(
            @AuthenticationPrincipal CustomerPrincipal principal) {
        requireCustomer(principal);
        return accountRequestService.ownRequests(principal.getId());
    }

    @PostMapping
    public AccountRequestViewDTO requestOpen(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @Valid @RequestBody CreateAccountRequestDTO request) {
        requireCustomer(principal);
        return accountRequestService.requestOpen(principal.getId(), request);
    }

    @PostMapping("/{requestId}/cancel")
    public AccountRequestViewDTO cancel(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable Long requestId) {
        requireCustomer(principal);
        return accountRequestService.cancel(principal.getId(), requestId);
    }

    @PostMapping("/status/{accountNumber}")
    public AccountRequestViewDTO requestStatusChange(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable String accountNumber,
            @Valid @RequestBody AccountStatusRequestDTO request) {
        requireCustomer(principal);
        return accountRequestService.requestStatusChange(principal.getId(), accountNumber, request);
    }

    private void requireCustomer(CustomerPrincipal principal) {
        if (!"CUSTOMER".equals(principal.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customer access required");
        }
    }
}
