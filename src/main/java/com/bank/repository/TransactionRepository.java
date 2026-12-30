package com.bank.repository;

import com.bank.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, String> {

    List<Transaction> findByAccountNumberOrderByTransactionDateDescTransactionIdDesc(
            String accountNumber);

    List<Transaction> findAllByOrderByTransactionDateDescTransactionIdDesc();

    List<Transaction> findByAccountNumberInOrderByTransactionDateDescTransactionIdDesc(
            Collection<String> accountNumbers);

    List<Transaction> findTop10ByTransactionTypeInOrderByTransactionDateDescTransactionIdDesc(
            Collection<String> transactionTypes);

    List<Transaction> findTop15ByOrderByTransactionDateDescTransactionIdDesc();

    List<Transaction> findByTransactionDateAfterOrderByTransactionDateAsc(LocalDateTime since);

    @Query("select coalesce(sum(transaction.amount), 0) from Transaction transaction " +
            "where transaction.transactionType = :transactionType")
    BigDecimal sumAmountByType(@Param("transactionType") String transactionType);

    @Query("select coalesce(sum(transaction.amount), 0) from Transaction transaction " +
            "where transaction.transactionType = :transactionType " +
            "and transaction.transactionDate >= :since")
    BigDecimal sumAmountByTypeSince(@Param("transactionType") String transactionType,
                                    @Param("since") LocalDateTime since);

    @Query("select coalesce(sum(transaction.amount), 0) from Transaction transaction " +
            "where transaction.accountNumber = :accountNumber " +
            "and transaction.transactionType = :transactionType " +
            "and transaction.transactionDate >= :since")
    BigDecimal sumAmountByAccountAndTypeSince(@Param("accountNumber") String accountNumber,
                                              @Param("transactionType") String transactionType,
                                              @Param("since") LocalDateTime since);

    @Query("select t from Transaction t " +
            "where t.accountNumber in :accountNumbers " +
            "and (:type is null or upper(t.transactionType) = upper(:type)) " +
            "and (:query is null or lower(t.transactionId) like lower(concat('%', :query, '%')) " +
            "or lower(t.accountNumber) like lower(concat('%', :query, '%')) " +
            "or lower(coalesce(t.description, '')) like lower(concat('%', :query, '%'))) " +
            "and (:fromDate is null or t.transactionDate >= :fromDate) " +
            "and (:toDate is null or t.transactionDate <= :toDate) " +
            "order by t.transactionDate desc, t.transactionId desc")
    Page<Transaction> searchByAccounts(@Param("accountNumbers") Collection<String> accountNumbers,
                                       @Param("query") String query,
                                       @Param("type") String type,
                                       @Param("fromDate") LocalDateTime fromDate,
                                       @Param("toDate") LocalDateTime toDate,
                                       Pageable pageable);

    @Query("select t from Transaction t " +
            "where (:type is null or upper(t.transactionType) = upper(:type)) " +
            "and (:accountNumber is null or lower(t.accountNumber) like lower(concat('%', :accountNumber, '%'))) " +
            "and (:query is null or lower(t.transactionId) like lower(concat('%', :query, '%')) " +
            "or lower(t.accountNumber) like lower(concat('%', :query, '%')) " +
            "or lower(coalesce(t.description, '')) like lower(concat('%', :query, '%'))) " +
            "and (:fromDate is null or t.transactionDate >= :fromDate) " +
            "and (:toDate is null or t.transactionDate <= :toDate) " +
            "order by t.transactionDate desc, t.transactionId desc")
    Page<Transaction> searchAll(@Param("query") String query,
                                @Param("type") String type,
                                @Param("accountNumber") String accountNumber,
                                @Param("fromDate") LocalDateTime fromDate,
                                @Param("toDate") LocalDateTime toDate,
                                Pageable pageable);
}
