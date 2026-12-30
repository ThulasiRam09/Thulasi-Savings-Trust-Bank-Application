package com.bank.repository;

import com.bank.model.CustomerProfilePhoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerProfilePhotoRepository extends JpaRepository<CustomerProfilePhoto, Long> {
    Optional<CustomerProfilePhoto> findByCustomer_Id(Long customerId);
    boolean existsByCustomer_Id(Long customerId);
    void deleteByCustomer_Id(Long customerId);
}
