package com.bank.service;

import com.bank.dto.BeneficiaryDTO;
import com.bank.dto.BeneficiaryRequestDTO;
import com.bank.exception.InvalidTransactionException;
import com.bank.exception.ResourceNotFoundException;
import com.bank.model.CustomerBeneficiary;
import com.bank.repository.AccountRepository;
import com.bank.repository.CustomerBeneficiaryRepository;
import com.bank.repository.CustomerIdentityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BeneficiaryService {

    private final CustomerBeneficiaryRepository beneficiaryRepository;
    private final CustomerIdentityRepository customerRepository;
    private final AccountRepository accountRepository;

    public BeneficiaryService(CustomerBeneficiaryRepository beneficiaryRepository,
                              CustomerIdentityRepository customerRepository,
                              AccountRepository accountRepository) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryDTO> list(Long customerId) {
        return beneficiaryRepository.findByCustomer_IdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public BeneficiaryDTO add(Long customerId, BeneficiaryRequestDTO request) {
        if (beneficiaryRepository.existsByCustomer_IdAndAccountNumber(
                customerId, request.getAccountNumber().trim())) {
            throw new InvalidTransactionException("This beneficiary is already saved");
        }
        customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        if (accountRepository.findByAccountNumberAndStatus(
                request.getAccountNumber().trim(), "ACTIVE")
                .isEmpty()) {
            throw new InvalidTransactionException(
                    "The recipient must have an active account at Thulasi Savings & Trust Bank");
        }
        CustomerBeneficiary beneficiary = new CustomerBeneficiary(
                customerRepository.getReferenceById(customerId),
                request.getName().trim(),
                request.getAccountNumber().trim(),
                request.getBankName().trim(),
                request.getIfscCode().toUpperCase());
        return toDTO(beneficiaryRepository.save(beneficiary));
    }

    @Transactional
    public BeneficiaryDTO update(Long customerId, Long beneficiaryId,
                                 BeneficiaryRequestDTO request) {
        CustomerBeneficiary beneficiary = beneficiaryRepository
                .findByIdAndCustomer_Id(beneficiaryId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found"));
        String accountNumber = request.getAccountNumber().trim();
        if (beneficiaryRepository.existsByCustomer_IdAndAccountNumberAndIdNot(
                customerId, accountNumber, beneficiaryId)) {
            throw new InvalidTransactionException("This beneficiary is already saved");
        }
        if (accountRepository.findByAccountNumberAndStatus(accountNumber, "ACTIVE").isEmpty()) {
            throw new InvalidTransactionException(
                    "The recipient must have an active account at Thulasi Savings & Trust Bank");
        }
        beneficiary.updateDetails(
                request.getName().trim(),
                accountNumber,
                request.getBankName().trim(),
                request.getIfscCode().toUpperCase());
        return toDTO(beneficiaryRepository.save(beneficiary));
    }

    @Transactional
    public void delete(Long customerId, Long beneficiaryId) {
        CustomerBeneficiary beneficiary = beneficiaryRepository
                .findByIdAndCustomer_Id(beneficiaryId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found"));
        beneficiaryRepository.delete(beneficiary);
    }

    private BeneficiaryDTO toDTO(CustomerBeneficiary beneficiary) {
        return new BeneficiaryDTO(
                beneficiary.getId(),
                beneficiary.getName(),
                beneficiary.getAccountNumber(),
                beneficiary.getBankName(),
                beneficiary.getIfscCode(),
                beneficiary.getCreatedAt());
    }
}
