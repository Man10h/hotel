package com.Man10h.roomservice.repository;


import com.Man10h.roomservice.model.entity.ReservationStatus;
import com.Man10h.roomservice.model.entity.RoomReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoomReservationRepository extends JpaRepository<RoomReservation, Long> {
    Optional<RoomReservation> findByBookingIdAndStatus(Long bookingId, ReservationStatus status);
    Optional<RoomReservation> findByBookingIdAndRoomIdAndStatus(Long bookingId, Long roomId, ReservationStatus status);
}
