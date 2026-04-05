package com.Man10h.bookingservice.repository;

import com.Man10h.bookingservice.model.entity.OutboxEvent;
import com.Man10h.bookingservice.model.entity.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findByStatus(OutboxStatus status, Pageable pageable);
}
