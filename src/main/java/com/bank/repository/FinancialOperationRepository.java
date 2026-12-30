package com.bank.repository;

import com.bank.model.FinancialOperation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinancialOperationRepository extends JpaRepository<FinancialOperation, String> {
}
