package com.bank.repository;

import com.bank.model.CustomerBeneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerBeneficiaryRepository extends JpaRepository<CustomerBeneficiary, Long> {

    List<CustomerBeneficiary> findByCustomer_IdOrderByCreatedAtDesc(Long customerId);

    Optional<CustomerBeneficiary> findByIdAndCustomer_Id(Long id, Long customerId);

    boolean existsByCustomer_IdAndAccountNumber(Long customerId, String accountNumber);

    boolean existsByCustomer_IdAndAccountNumberAndIdNot(Long customerId, String accountNumber, Long id);
}
