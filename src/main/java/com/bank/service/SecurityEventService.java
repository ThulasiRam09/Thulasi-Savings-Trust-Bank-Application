package com.bank.service;

import com.bank.model.SecurityEvent;
import com.bank.repository.SecurityEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SecurityEventService {

    private final SecurityEventRepository securityEventRepository;

    public SecurityEventService(SecurityEventRepository securityEventRepository) {
        this.securityEventRepository = securityEventRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String type, String email, Long actorId, String clientIp, String details) {
        securityEventRepository.save(new SecurityEvent(type, email, actorId, clientIp, details));
    }
}
