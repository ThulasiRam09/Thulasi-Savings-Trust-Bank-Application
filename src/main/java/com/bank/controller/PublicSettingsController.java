package com.bank.controller;

import com.bank.dto.PublicBankSettingsDTO;
import com.bank.service.BankSettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class PublicSettingsController {

    private final BankSettingsService bankSettingsService;

    public PublicSettingsController(BankSettingsService bankSettingsService) {
        this.bankSettingsService = bankSettingsService;
    }

    @GetMapping("/public")
    public PublicBankSettingsDTO publicSettings() {
        return bankSettingsService.publicSettings();
    }
}
