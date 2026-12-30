package com.bank.service;

import com.bank.dto.AdminNotificationDTO;
import com.bank.model.AdminNotification;
import com.bank.repository.AdminNotificationRepository;
import com.bank.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class AdminNotificationService {
    private final AdminNotificationRepository repository;

    public AdminNotificationService(AdminNotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void create(String title, String message, String category,
                       Long customerId, Long requestId, String accountNumber) {
        repository.save(new AdminNotification(title, message, category,
                customerId, requestId, accountNumber));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> center() {
        List<AdminNotificationDTO> items = repository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(this::toDTO)
                .toList();
        return Map.of("unreadCount", repository.countByReadFalse(), "items", items);
    }

    @Transactional
    public void markRead(Long id) {
        AdminNotification notification = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        notification.setRead(true);
        repository.save(notification);
    }

    @Transactional
    public void markAllRead() {
        repository.findTop100ByOrderByCreatedAtDesc().stream()
                .filter(notification -> !notification.isRead())
                .forEach(notification -> notification.setRead(true));
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Notification not found");
        }
        repository.deleteById(id);
    }

    private AdminNotificationDTO toDTO(AdminNotification notification) {
        return new AdminNotificationDTO(
                notification.getId(), notification.getTitle(), notification.getMessage(),
                notification.getCategory(), notification.isRead(), notification.getCustomerId(),
                notification.getRequestId(), notification.getAccountNumber(),
                notification.getCreatedAt());
    }
}
