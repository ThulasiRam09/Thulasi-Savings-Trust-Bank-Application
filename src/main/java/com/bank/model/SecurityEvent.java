package com.bank.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "security_event")
public class SecurityEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(length = 254)
    private String email;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(name = "client_ip", length = 64)
    private String clientIp;

    @Column(length = 255)
    private String details;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected SecurityEvent() {
    }

    public SecurityEvent(String eventType, String email, Long actorUserId, String clientIp,
                         String details) {
        this.eventType = eventType;
        this.email = email;
        this.actorUserId = actorUserId;
        this.clientIp = clientIp;
        this.details = details;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getEventType() { return eventType; }
    public String getEmail() { return email; }
    public Long getActorUserId() { return actorUserId; }
    public String getClientIp() { return clientIp; }
    public String getDetails() { return details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
