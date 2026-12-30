package com.bank.repository;

import com.bank.model.SecurityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {

    long countByEventTypeAndEmailAndCreatedAtAfter(String eventType, String email,
                                                   LocalDateTime createdAt);

    long countByEventTypeAndCreatedAtAfter(String eventType, LocalDateTime createdAt);

    @Query("select count(distinct event.actorUserId) from SecurityEvent event " +
            "where event.eventType = :eventType and event.actorUserId is not null " +
            "and event.createdAt >= :since")
    long countDistinctActors(@Param("eventType") String eventType,
                             @Param("since") LocalDateTime since);

    List<SecurityEvent> findTop25ByOrderByCreatedAtDesc();
}
