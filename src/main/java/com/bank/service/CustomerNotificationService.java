package com.bank.service;

import com.bank.dto.CustomerNotificationDTO;
import com.bank.exception.ResourceNotFoundException;
import com.bank.model.CustomerNotification;
import com.bank.repository.CustomerNotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class CustomerNotificationService {

    private final CustomerNotificationRepository repository;

    public CustomerNotificationService(CustomerNotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void create(Long customerId, String title, String message,
                       String category, String referenceId, String accountNumber) {
        if (customerId == null) return;
        repository.save(new CustomerNotification(
                customerId,
                truncate(title, 120),
                truncate(message, 500),
                truncate(category, 40),
                referenceId == null ? null : truncate(referenceId, 64),
                accountNumber == null ? null : truncate(accountNumber, 20)));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> center(Long customerId) {
        List<CustomerNotificationDTO> items = repository
                .findTop50ByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toDTO)
                .toList();
        long unreadCount = repository.countByCustomerIdAndReadFalse(customerId);
        return Map.of("unreadCount", unreadCount, "items", items);
    }

    @Transactional
    public void markRead(Long customerId, Long notificationId) {
        CustomerNotification notification = repository
                .findByIdAndCustomerId(notificationId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        notification.setRead(true);
    }

    @Transactional
    public void markAllRead(Long customerId) {
        repository.findTop50ByCustomerIdOrderByCreatedAtDesc(customerId)
                .forEach(item -> item.setRead(true));
    }

    @Transactional
    public void delete(Long customerId, Long notificationId) {
        CustomerNotification notification = repository
                .findByIdAndCustomerId(notificationId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        repository.delete(notification);
    }

    private CustomerNotificationDTO toDTO(CustomerNotification item) {
        return new CustomerNotificationDTO(
                item.getId(),
                item.getTitle(),
                item.getMessage(),
                item.getCategory(),
                item.isRead(),
                item.getReferenceId(),
                item.getAccountNumber(),
                item.getCreatedAt());
    }

    private String truncate(String value, int maxLen) {
        if (value == null) return "";
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
