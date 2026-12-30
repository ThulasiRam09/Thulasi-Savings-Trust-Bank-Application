package com.bank.repository;

import com.bank.model.AccountPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountPolicyRepository extends JpaRepository<AccountPolicy, String> {
}
