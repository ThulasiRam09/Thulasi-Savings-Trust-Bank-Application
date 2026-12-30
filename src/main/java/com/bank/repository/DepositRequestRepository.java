package com.bank.repository;

import com.bank.model.DepositRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DepositRequestRepository extends JpaRepository<DepositRequest, Long> {

    List<DepositRequest> findByCustomer_IdOrderByCreatedAtDesc(Long customerId);

    List<DepositRequest> findAllByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from DepositRequest request where request.id = :id")
    Optional<DepositRequest> findByIdForUpdate(@Param("id") Long id);
}
