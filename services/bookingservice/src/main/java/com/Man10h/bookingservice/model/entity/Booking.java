package com.Man10h.bookingservice.model.entity;

import com.Man10h.bookingservice.model.request.ModifyBookingRequest;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;

    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;

    @Column(name = "total_price", nullable = false)
    private Double totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private BookingStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "saga_status", nullable = false)
    private SagaStatus sagaStatus;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "pending_room_id")
    private Long pendingRoomId;

    @Column(name = "pending_check_in_date")
    private LocalDate pendingCheckInDate;

    @Column(name = "pending_check_out_date")
    private LocalDate pendingCheckOutDate;

    @Column(name = "pending_total_price")
    private Double pendingTotalPrice;

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void markRoomReserved() {
        this.sagaStatus = SagaStatus.ROOM_RESERVED;
    }

    public void markPaymentDone() {
        this.sagaStatus = SagaStatus.PAYMENT_DONE;
    }

    public void confirm() {
        this.status = BookingStatus.CONFIRMED;
        this.sagaStatus = SagaStatus.COMPLETED;
    }

    public void startCompensation(String reason) {
        this.sagaStatus = SagaStatus.COMPENSATING;
        this.failureReason = reason;
    }

    public void cancel(String reason) {
        this.status = BookingStatus.CANCELLED;
        this.sagaStatus = SagaStatus.COMPENSATED;
        this.failureReason = reason;
    }

    public void modify(ModifyBookingRequest request){
        this.checkInDate = request.getCheckInDate();
        this.checkOutDate = request.getCheckOutDate();
        this.roomId = request.getRoomId();
    }

    public void applyPendingModify() {
        this.roomId = this.pendingRoomId;
        this.checkInDate = this.pendingCheckInDate;
        this.checkOutDate = this.pendingCheckOutDate;
        this.totalPrice = this.pendingTotalPrice;
    }

    public void clearPendingModify() {
        this.pendingRoomId = null;
        this.pendingCheckInDate = null;
        this.pendingCheckOutDate = null;
        this.pendingTotalPrice = null;
    }
}
