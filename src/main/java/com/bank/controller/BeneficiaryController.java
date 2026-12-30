package com.bank.controller;

import com.bank.dto.BeneficiaryDTO;
import com.bank.dto.BeneficiaryRequestDTO;
import com.bank.security.CustomerPrincipal;
import com.bank.service.BeneficiaryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @GetMapping
    public List<BeneficiaryDTO> list(@AuthenticationPrincipal CustomerPrincipal principal) {
        return beneficiaryService.list(principal.getId());
    }

    @PostMapping
    public ResponseEntity<BeneficiaryDTO> add(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @Valid @RequestBody BeneficiaryRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(beneficiaryService.add(principal.getId(), request));
    }

    @PutMapping("/{id}")
    public BeneficiaryDTO update(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody BeneficiaryRequestDTO request) {
        return beneficiaryService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal CustomerPrincipal principal,
                                       @PathVariable Long id) {
        beneficiaryService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
