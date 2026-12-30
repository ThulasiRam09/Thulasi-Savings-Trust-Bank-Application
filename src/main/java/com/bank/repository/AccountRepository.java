package com.bank.repository;

import com.bank.model.BankUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<BankUser, String> {

    List<BankUser> findAllByOrderByAccountNumberAsc();

    Optional<BankUser> findByAccountNumberAndStatus(String accountNumber, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from BankUser account where account.accountNumber = :accountNumber")
    Optional<BankUser> findByIdForUpdate(@Param("accountNumber") String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from BankUser account " +
            "where account.accountNumber = :accountNumber and account.status = :status")
    Optional<BankUser> findByAccountNumberAndStatusForUpdate(
            @Param("accountNumber") String accountNumber,
            @Param("status") String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from BankUser account " +
            "where account.accountNumber in :accountNumbers " +
            "order by account.accountNumber")
    List<BankUser> findByAccountNumbersForUpdate(
            @Param("accountNumbers") Collection<String> accountNumbers);

    @Query(value = "SELECT COUNT(*) AS total, " +
            "COALESCE(SUM(CASE WHEN status = 'ACTIVE' THEN 1 ELSE 0 END), 0) AS active, " +
    "COALESCE(SUM(CASE WHEN status = 'FROZEN' THEN 1 ELSE 0 END), 0) AS frozen, " +
    "COALESCE(SUM(CASE WHEN status = 'CLOSED' THEN 1 ELSE 0 END), 0) AS closed, " +
    "COALESCE(SUM(CASE WHEN status = 'ACTIVE' THEN balance ELSE 0 END), 0) AS totalBalance " +
            "FROM bank_user", nativeQuery = true)
    BankSummaryProjection getBankSummary();

    interface BankSummaryProjection {
        long getTotal();

        long getActive();

        long getFrozen();

        long getClosed();

        java.math.BigDecimal getTotalBalance();
    }
}
