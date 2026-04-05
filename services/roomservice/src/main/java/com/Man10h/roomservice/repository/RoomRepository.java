package com.Man10h.roomservice.repository;

import com.Man10h.roomservice.model.entity.Room;
import com.Man10h.roomservice.model.entity.RoomStatus;
import com.Man10h.roomservice.model.entity.RoomType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    Page<Room> findBy(Pageable pageable);

    Optional<Room> findById(Long id);

    @Query("""
   select r from Room r
   where (:roomNumber is null OR r.roomNumber like concat('%', :roomNumber, '%') )
   and (:pricePerNight is null OR r.pricePerNight <= :pricePerNight )
   and (:floor is null OR r.floor = :floor )
   and (:roomType is null OR r.roomType = :roomType )
   and r.roomStatus = :status
""")
    Page<Room> findRooms(
        @Param("roomNumber") String roomNumber,
        @Param("pricePerNight") Double pricePerNight,
        @Param("floor") Integer floor,
        @Param("roomType") RoomType roomType,
        @Param("status") RoomStatus status,
        Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :id")
    Optional<Room> findByIdForUpdate(Long id);
}
