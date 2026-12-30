package com.bank.repository;

import com.bank.model.BankSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankSettingsRepository extends JpaRepository<BankSettings, Long> {
}
