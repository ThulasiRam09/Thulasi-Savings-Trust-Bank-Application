package com.bank.repository;

import com.bank.model.CustomerIdentity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerIdentityRepository extends JpaRepository<CustomerIdentity, Long> {

    Optional<CustomerIdentity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByMobile(String mobile);

    boolean existsByMobileAndIdNot(String mobile, Long id);

    long countByRole(String role);

    long countByRoleAndStatus(String role, String status);

    List<CustomerIdentity> findTop10ByRoleOrderByCreatedAtDesc(String role);

    @Query("select customer from CustomerIdentity customer " +
            "where customer.role = 'CUSTOMER' " +
            "and (:status is null or customer.status = :status) " +
            "and (:query is null or customer.id = :customerId " +
            "or lower(customer.fullName) like lower(concat('%', :query, '%')) " +
            "or lower(customer.email) like lower(concat('%', :query, '%')) " +
            "or customer.mobile like concat('%', :query, '%') " +
            "or exists (select link.accountNumber from CustomerAccount link " +
            "where link.customer = customer " +
            "and lower(link.accountNumber) like lower(concat('%', :query, '%')))) " +
            "order by customer.createdAt desc")
    List<CustomerIdentity> searchCustomers(@Param("query") String query,
                                           @Param("status") String status,
                                           @Param("customerId") Long customerId);
}
