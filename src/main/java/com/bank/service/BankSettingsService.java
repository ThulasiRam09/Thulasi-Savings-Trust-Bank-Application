package com.bank.service;

import com.bank.dto.BankSettingsDTO;
import com.bank.dto.PublicBankSettingsDTO;
import com.bank.exception.InvalidTransactionException;
import com.bank.model.AccountPolicy;
import com.bank.model.AdminAuditLog;
import com.bank.model.BankSettings;
import com.bank.repository.AccountPolicyRepository;
import com.bank.repository.AdminAuditLogRepository;
import com.bank.repository.BankSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class BankSettingsService {

    private static final Set<String> VALID_ACCOUNT_TYPES = Set.of("SAVINGS", "CURRENT", "SALARY");

    private final BankSettingsRepository settingsRepository;
    private final AccountPolicyRepository policyRepository;
    private final AdminAuditLogRepository auditLogRepository;

    public BankSettingsService(BankSettingsRepository settingsRepository,
                               AccountPolicyRepository policyRepository,
                               AdminAuditLogRepository auditLogRepository) {
        this.settingsRepository = settingsRepository;
        this.policyRepository = policyRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public BankSettings getSettings() {
        return settingsRepository.findById(BankSettings.SINGLETON_ID)
                .orElseGet(() -> settingsRepository.saveAndFlush(new BankSettings()));
    }

    @Transactional(readOnly = true)
    public PublicBankSettingsDTO publicSettings() {
        BankSettings settings = settingsRepository.findById(BankSettings.SINGLETON_ID)
                .orElseGet(BankSettings::new);
        return new PublicBankSettingsDTO(
                settings.getBankName(),
                settings.getTagline(),
                settings.getOperationalNotice(),
                parseAccountTypes(settings.getSupportedAccountTypes()),
                settings.getSavingsMinBalance(),
                settings.getCurrentMinBalance(),
                settings.getSalaryMinBalance(),
                settings.getMaxDepositAmount(),
                settings.getMaxWithdrawalAmount(),
                settings.getMaxTransferAmount(),
                settings.getDailyWithdrawalLimit(),
                settings.getDailyTransferLimit(),
                settings.isRequireAdminApprovalForAccounts());
    }

    @Transactional(readOnly = true)
    public BankSettingsDTO adminSettings() {
        return toDTO(settingsRepository.findById(BankSettings.SINGLETON_ID)
                .orElseGet(BankSettings::new));
    }

    @Transactional
    public BankSettingsDTO updateSettings(Long adminId, BankSettingsDTO dto) {
        List<String> normalizedTypes = dto.supportedAccountTypes().stream()
                .map(type -> type == null ? "" : type.trim().toUpperCase(Locale.ROOT))
                .filter(type -> !type.isBlank())
                .distinct()
                .toList();
        if (normalizedTypes.isEmpty() || !VALID_ACCOUNT_TYPES.containsAll(normalizedTypes)) {
            throw new InvalidTransactionException(
                    "Supported account types must be chosen from SAVINGS, CURRENT, and SALARY");
        }
        if (dto.dailyWithdrawalLimit().compareTo(dto.maxWithdrawalAmount()) < 0) {
            throw new InvalidTransactionException(
                    "Daily withdrawal limit must be at least the single withdrawal limit");
        }
        if (dto.dailyTransferLimit().compareTo(dto.maxTransferAmount()) < 0) {
            throw new InvalidTransactionException(
                    "Daily transfer limit must be at least the single transfer limit");
        }

        BankSettings settings = getSettings();
        settings.setBankName(dto.bankName().trim());
        settings.setTagline(dto.tagline().trim());
        settings.setOperationalNotice(cleanOptional(dto.operationalNotice(), 500));
        settings.setSupportedAccountTypes(String.join(",", normalizedTypes));
        settings.setSavingsMinBalance(dto.savingsMinBalance());
        settings.setCurrentMinBalance(dto.currentMinBalance());
        settings.setSalaryMinBalance(dto.salaryMinBalance());
        settings.setMaxDepositAmount(dto.maxDepositAmount());
        settings.setMaxWithdrawalAmount(dto.maxWithdrawalAmount());
        settings.setMaxTransferAmount(dto.maxTransferAmount());
        settings.setDailyWithdrawalLimit(dto.dailyWithdrawalLimit());
        settings.setDailyTransferLimit(dto.dailyTransferLimit());
        settings.setRequireAdminApprovalForAccounts(dto.requireAdminApprovalForAccounts());
        settings.setUpdatedBy(adminId);
        settings = settingsRepository.saveAndFlush(settings);

        auditLogRepository.save(new AdminAuditLog(
                adminId,
                null,
                "BANK_SETTINGS_UPDATED",
                "Updated bank settings (" + settings.getBankName() + ", types="
                        + settings.getSupportedAccountTypes() + ")"));
        return toDTO(settings);
    }

    @Transactional(readOnly = true)
    public boolean isAccountTypeSupported(String accountType) {
        if (accountType == null) return false;
        String normalized = accountType.trim().toUpperCase(Locale.ROOT);
        BankSettings settings = settingsRepository.findById(BankSettings.SINGLETON_ID)
                .orElseGet(BankSettings::new);
        return parseAccountTypes(settings.getSupportedAccountTypes()).contains(normalized);
    }

    @Transactional(readOnly = true)
    public BigDecimal effectiveMinBalance(String accountNumber, String accountType) {
        AccountPolicy policy = policyRepository.findById(accountNumber).orElse(null);
        if (policy != null && policy.getMinBalanceOverride() != null) {
            return policy.getMinBalanceOverride();
        }
        BankSettings settings = settingsRepository.findById(BankSettings.SINGLETON_ID)
                .orElseGet(BankSettings::new);
        return defaultMinBalance(settings, accountType);
    }

    @Transactional(readOnly = true)
    public BigDecimal effectiveDailyWithdrawalLimit(String accountNumber) {
        AccountPolicy policy = policyRepository.findById(accountNumber).orElse(null);
        if (policy != null && policy.getDailyWithdrawalLimit() != null) {
            return policy.getDailyWithdrawalLimit();
        }
        BankSettings settings = settingsRepository.findById(BankSettings.SINGLETON_ID)
                .orElseGet(BankSettings::new);
        return settings.getDailyWithdrawalLimit();
    }

    @Transactional(readOnly = true)
    public BigDecimal effectiveDailyTransferLimit(String accountNumber) {
        AccountPolicy policy = policyRepository.findById(accountNumber).orElse(null);
        if (policy != null && policy.getDailyTransferLimit() != null) {
            return policy.getDailyTransferLimit();
        }
        BankSettings settings = settingsRepository.findById(BankSettings.SINGLETON_ID)
                .orElseGet(BankSettings::new);
        return settings.getDailyTransferLimit();
    }

    public BigDecimal defaultMinBalance(BankSettings settings, String accountType) {
        if (accountType == null) return settings.getSavingsMinBalance();
        return switch (accountType.trim().toUpperCase(Locale.ROOT)) {
            case "CURRENT" -> settings.getCurrentMinBalance();
            case "SALARY" -> settings.getSalaryMinBalance();
            default -> settings.getSavingsMinBalance();
        };
    }

    public List<String> parseAccountTypes(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of("SAVINGS", "CURRENT", "SALARY");
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .map(s -> s.toUpperCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    private String cleanOptional(String value, int maxLen) {
        if (value == null || value.isBlank()) return null;
        String trimmed = value.trim();
        return trimmed.length() <= maxLen ? trimmed : trimmed.substring(0, maxLen);
    }

    private BankSettingsDTO toDTO(BankSettings s) {
        return new BankSettingsDTO(
                s.getBankName(),
                s.getTagline(),
                s.getOperationalNotice(),
                parseAccountTypes(s.getSupportedAccountTypes()),
                s.getSavingsMinBalance(),
                s.getCurrentMinBalance(),
                s.getSalaryMinBalance(),
                s.getMaxDepositAmount(),
                s.getMaxWithdrawalAmount(),
                s.getMaxTransferAmount(),
                s.getDailyWithdrawalLimit(),
                s.getDailyTransferLimit(),
                s.isRequireAdminApprovalForAccounts(),
                s.getUpdatedAt(),
                s.getUpdatedBy());
    }
}
