package com.bank.repository;

import com.bank.model.CustomerAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerAccountRepository extends JpaRepository<CustomerAccount, String> {

    List<CustomerAccount> findByCustomer_IdOrderByLinkedAtDesc(Long customerId);

    Optional<CustomerAccount> findByCustomer_IdAndAccountNumber(Long customerId,
                                                                  String accountNumber);

    boolean existsByCustomer_IdAndAccountNumber(Long customerId, String accountNumber);

    long countByCustomer_Id(Long customerId);
}
