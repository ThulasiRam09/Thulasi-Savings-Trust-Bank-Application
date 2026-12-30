package com.bank.security;

import com.bank.model.CustomerIdentity;
import com.bank.repository.CustomerIdentityRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomerIdentityDetailsService implements UserDetailsService {

    private final CustomerIdentityRepository customerRepository;

    public CustomerIdentityDetailsService(CustomerIdentityRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        CustomerIdentity customer = customerRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));

        return new CustomerPrincipal(
                customer.getId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getMobile(),
                customer.getPasswordHash(),
                customer.getRole(),
                customer.getStatus());
    }
}
