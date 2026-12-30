package com.bank.controller;

import com.bank.dto.DepositRequestViewDTO;
import com.bank.security.CustomerPrincipal;
import com.bank.service.DepositRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/deposit-requests")
public class DepositRequestController {

    private final DepositRequestService depositRequestService;

    public DepositRequestController(DepositRequestService depositRequestService) {
        this.depositRequestService = depositRequestService;
    }

    @GetMapping
    public List<DepositRequestViewDTO> ownRequests(
            @AuthenticationPrincipal CustomerPrincipal principal) {
        requireCustomer(principal);
        return depositRequestService.ownRequests(principal.getId());
    }

    private void requireCustomer(CustomerPrincipal principal) {
        if (!"CUSTOMER".equals(principal.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customer access required");
        }
    }
}
