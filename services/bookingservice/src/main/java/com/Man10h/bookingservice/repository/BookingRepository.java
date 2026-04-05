package com.Man10h.bookingservice.repository;

import com.Man10h.bookingservice.model.entity.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    Page<Booking> findByUserId(String userId, Pageable pageable);
    Optional<Booking> findByUserIdAndId(String userId, Long id);
}
