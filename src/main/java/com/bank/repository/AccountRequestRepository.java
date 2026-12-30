package com.bank.repository;

import com.bank.model.AccountRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AccountRequestRepository extends JpaRepository<AccountRequest, Long> {

    List<AccountRequest> findByCustomer_IdOrderByCreatedAtDesc(Long customerId);

    List<AccountRequest> findAllByOrderByCreatedAtDesc();

    long countByStatus(String status);

    boolean existsByCustomer_IdAndRequestTypeAndStatus(
            Long customerId, String requestType, String status);

    boolean existsByCustomer_IdAndRequestTypeAndAccountNumberAndStatus(
            Long customerId, String requestType, String accountNumber, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from AccountRequest request where request.id = :id")
    Optional<AccountRequest> findByIdForUpdate(@Param("id") Long id);
}
