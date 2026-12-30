package com.bank.security;

import com.bank.repository.CustomerIdentityRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class CustomerStatusFilter extends OncePerRequestFilter {

    private final CustomerIdentityRepository customerRepository;

    public CustomerStatusFilter(CustomerIdentityRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof CustomerPrincipal principal
                && customerRepository.findById(principal.getId())
                        .map(customer -> !"ACTIVE".equals(customer.getStatus()))
                        .orElse(true)) {
            SecurityContextHolder.clearContext();
            if (request.getSession(false) != null) {
                request.getSession(false).invalidate();
            }
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":401,\"message\":\"Account access is disabled\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
