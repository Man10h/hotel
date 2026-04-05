package com.Man10h.roomservice.repository;

import com.Man10h.roomservice.model.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;


public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
    boolean existsByEventId(String id);
}
