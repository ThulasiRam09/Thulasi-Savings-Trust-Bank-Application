package com.bank.service;

import com.bank.dto.DepositRequestViewDTO;
import com.bank.model.CustomerIdentity;
import com.bank.model.DepositRequest;
import com.bank.repository.DepositRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepositRequestService {

    private final DepositRequestRepository depositRequestRepository;

    public DepositRequestService(DepositRequestRepository depositRequestRepository) {
        this.depositRequestRepository = depositRequestRepository;
    }

    @Transactional(readOnly = true)
    public List<DepositRequestViewDTO> ownRequests(Long customerId) {
        return depositRequestRepository.findByCustomer_IdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DepositRequestViewDTO> allRequests() {
        return depositRequestRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDTO)
                .toList();
    }

    private DepositRequestViewDTO toDTO(DepositRequest request) {
        CustomerIdentity customer = request.getCustomer();
        return new DepositRequestViewDTO(
                request.getId(), customer.getId(), customer.getFullName(), customer.getEmail(),
                request.getAccountNumber(), request.getAmount(), request.getBankReference(),
                request.getStatus(), request.getCreatedAt(), request.getReviewedAt(),
                request.getReviewedBy(), request.getReviewNote());
    }
}
