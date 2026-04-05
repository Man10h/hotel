package com.Man10h.bookingservice.saga;

import com.Man10h.bookingservice.exception.BookingNotFoundException;
import com.Man10h.bookingservice.exception.GlobalException;
import com.Man10h.bookingservice.model.entity.Booking;
import com.Man10h.bookingservice.model.entity.BookingStatus;
import com.Man10h.bookingservice.model.entity.OutboxEvent;
import com.Man10h.bookingservice.model.entity.OutboxStatus;
import com.Man10h.bookingservice.model.entity.SagaStatus;
import com.Man10h.bookingservice.model.event.CancelBookingEvent;
import com.Man10h.bookingservice.model.event.ConfirmBookingEvent;
import com.Man10h.bookingservice.model.event.CreateBookingEvent;
import com.Man10h.bookingservice.model.event.PaymentFailedEvent;
import com.Man10h.bookingservice.model.event.PaymentSuccessEvent;
import com.Man10h.bookingservice.model.event.RoomReleaseFailedEvent;
import com.Man10h.bookingservice.model.event.RoomReleasedEvent;
import com.Man10h.bookingservice.model.event.RoomReserveFailedEvent;
import com.Man10h.bookingservice.model.event.RoomReservedEvent;
import com.Man10h.bookingservice.repository.BookingRepository;
import com.Man10h.bookingservice.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class SagaOrchestrator {
    private final OutboxRepository outboxRepository;
    private final BookingRepository bookingRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void onRoomReserve(RoomReservedEvent event){
        Booking booking = bookingRepository.findById(event.bookingId())
            .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + event.bookingId()));

        if (booking.getSagaStatus() == SagaStatus.STARTED) {
            booking.markRoomReserved();
            bookingRepository.save(booking);
            log.info("Saga: room reserved bookingId={}", event.bookingId());
            return;
        }

        if (booking.getSagaStatus() == SagaStatus.MODIFY_STARTED
            && booking.getPendingRoomId() != null
            && booking.getPendingRoomId().equals(event.roomId())) {
            booking.setSagaStatus(SagaStatus.NEW_ROOM_RESERVED);
            bookingRepository.save(booking);

            CancelBookingEvent cancelEvent = new CancelBookingEvent(
                booking.getId(),
                booking.getRoomId(),
                booking.getUserId(),
                UUID.randomUUID().toString()
            );
            saveOutboxEvent("BOOKING_CANCELLED", booking.getId(), cancelEvent);
            return;
        }

        if (booking.getSagaStatus() == SagaStatus.COMPENSATING
            && "MODIFY_UPDATE_FAILED".equals(booking.getFailureReason())
            && booking.getRoomId().equals(event.roomId())) {
            booking.clearPendingModify();
            booking.setSagaStatus(SagaStatus.MODIFY_FAILED);
            booking.setFailureReason("Modify failed");
            bookingRepository.save(booking);
            return;
        }

        if (booking.getSagaStatus() == SagaStatus.COMPENSATING
            && "CANCEL_UPDATE_FAILED".equals(booking.getFailureReason())
            && booking.getRoomId().equals(event.roomId())) {
            booking.setSagaStatus(SagaStatus.CANCEL_FAILED);
            booking.setFailureReason("Cancel failed");
            bookingRepository.save(booking);
            return;
        }

        log.warn("onRoomReserve: duplicate event bookingId={} - skipping", event.bookingId());
    }

    @Transactional
    public void onRoomReservedFailed(RoomReserveFailedEvent event){
        Optional<Booking> optionalBooking = bookingRepository.findById(event.bookingId());
        if(optionalBooking.isEmpty()){
            throw new BookingNotFoundException("Booking not found");
        }

        Booking booking = optionalBooking.get();
        if (booking.getSagaStatus() == SagaStatus.MODIFY_STARTED
            && booking.getPendingRoomId() != null
            && booking.getPendingRoomId().equals(event.roomId())) {
            booking.clearPendingModify();
            booking.setSagaStatus(SagaStatus.MODIFY_FAILED);
            booking.setFailureReason("New room reservation failed");
            bookingRepository.save(booking);
            return;
        }

        if (booking.getSagaStatus() == SagaStatus.COMPENSATING
            && "MODIFY_UPDATE_FAILED".equals(booking.getFailureReason())
            && booking.getRoomId().equals(event.roomId())) {
            booking.clearPendingModify();
            booking.setStatus(BookingStatus.FAILED);
            booking.setSagaStatus(SagaStatus.MODIFY_FAILED);
            booking.setFailureReason("Modify failed");
            bookingRepository.save(booking);
            return;
        }

        booking.cancel("Room Reservation failed");
        bookingRepository.save(booking);
    }

    @Transactional
    public void onPaymentSuccess(PaymentSuccessEvent event){
        Optional<Booking> optionalBooking = bookingRepository.findById(event.bookingId());
        if(optionalBooking.isEmpty()){
            throw new BookingNotFoundException("Booking not found");
        }
        Booking booking = optionalBooking.get();
        booking.confirm();
        booking.markPaymentDone();
        bookingRepository.save(booking);

        ConfirmBookingEvent confirmBookingEvent = new ConfirmBookingEvent(
            UUID.randomUUID().toString(),
            booking.getId(),
            event.paymentId()
        );

        saveOutboxEvent("BOOKING_CONFIRMED", booking.getId(), confirmBookingEvent);
    }

    @Transactional
    public void onPaymentFailed(PaymentFailedEvent event){
        Optional<Booking> optionalBooking = bookingRepository.findById(event.bookingId());
        if(optionalBooking.isEmpty()){
            throw new BookingNotFoundException("Booking not found");
        }
        Booking booking = optionalBooking.get();
        booking.startCompensation("Payment failed, Start Compensation");
        bookingRepository.save(booking);

        CancelBookingEvent cancelEvent = new CancelBookingEvent(
            booking.getId(),
            booking.getRoomId(),
            booking.getUserId(),
            UUID.randomUUID().toString()
        );

        saveOutboxEvent("BOOKING_CANCELLED", booking.getId(), cancelEvent);

        booking.cancel("Payment failed, End Compensation");
        bookingRepository.save(booking);
    }

    @Transactional
    public void onRoomReleased(RoomReleasedEvent event) {
        Booking booking = bookingRepository.findById(event.bookingId())
            .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + event.bookingId()));

        if (booking.getSagaStatus() == SagaStatus.NEW_ROOM_RESERVED
            && booking.getRoomId().equals(event.roomId())) {
            booking.setSagaStatus(SagaStatus.OLD_ROOM_RELEASED);
            bookingRepository.save(booking);

            try {
                booking.applyPendingModify();
                booking.clearPendingModify();
                booking.setSagaStatus(SagaStatus.MODIFY_COMPLETED);
                booking.setFailureReason(null);
                bookingRepository.save(booking);
            } catch (Exception e) {
                booking.setSagaStatus(SagaStatus.COMPENSATING);
                booking.setFailureReason("MODIFY_UPDATE_FAILED");
                bookingRepository.save(booking);

                CancelBookingEvent cancelEvent = new CancelBookingEvent(
                    booking.getId(),
                    booking.getPendingRoomId(),
                    booking.getUserId(),
                    UUID.randomUUID().toString()
                );
                saveOutboxEvent("BOOKING_CANCELLED", booking.getId(), cancelEvent);
            }
            return;
        }

        if (booking.getSagaStatus() == SagaStatus.COMPENSATING
            && booking.getPendingRoomId() != null
            && booking.getPendingRoomId().equals(event.roomId())) {
            if ("MODIFY_UPDATE_FAILED".equals(booking.getFailureReason())) {
                CreateBookingEvent createBookingEvent = new CreateBookingEvent(
                    booking.getId(),
                    booking.getRoomId(),
                    booking.getUserId(),
                    booking.getCheckInDate(),
                    booking.getCheckOutDate(),
                    booking.getTotalPrice(),
                    UUID.randomUUID().toString()
                );
                saveOutboxEvent("BOOKING_CREATED", booking.getId(), createBookingEvent);
                return;
            }

            booking.clearPendingModify();
            booking.setSagaStatus(SagaStatus.MODIFY_FAILED);
            booking.setFailureReason("Modify failed");
            bookingRepository.save(booking);
        }

        if (booking.getSagaStatus() == SagaStatus.CANCEL_STARTED
            && booking.getRoomId().equals(event.roomId())) {
            log.info("Saga orchestrator receive event and start to handle booking status cancel");
            booking.setSagaStatus(SagaStatus.ROOM_RELEASED);
            bookingRepository.save(booking);

            try {
                log.info("Cancel successfully");
                booking.setStatus(BookingStatus.CANCELLED);
                booking.setSagaStatus(SagaStatus.CANCEL_COMPLETED);
                booking.setFailureReason(null);
                bookingRepository.save(booking);
            } catch (Exception e) {
                log.info("Cancel failed");
                booking.setSagaStatus(SagaStatus.COMPENSATING);
                booking.setFailureReason("CANCEL_UPDATE_FAILED");
                bookingRepository.save(booking);

                CreateBookingEvent createBookingEvent = new CreateBookingEvent(
                    booking.getId(),
                    booking.getRoomId(),
                    booking.getUserId(),
                    booking.getCheckInDate(),
                    booking.getCheckOutDate(),
                    booking.getTotalPrice(),
                    UUID.randomUUID().toString()
                );
                saveOutboxEvent("BOOKING_CREATED", booking.getId(), createBookingEvent);
            }
        }
    }

    @Transactional
    public void onRoomReleaseFailed(RoomReleaseFailedEvent event) {
        Booking booking = bookingRepository.findById(event.bookingId())
            .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + event.bookingId()));

        if (booking.getSagaStatus() == SagaStatus.NEW_ROOM_RESERVED
            && booking.getRoomId().equals(event.roomId())) {
            booking.setSagaStatus(SagaStatus.COMPENSATING);
            booking.setFailureReason("MODIFY_RELEASE_OLD_FAILED");
            bookingRepository.save(booking);

            CancelBookingEvent cancelEvent = new CancelBookingEvent(
                booking.getId(),
                booking.getPendingRoomId(),
                booking.getUserId(),
                UUID.randomUUID().toString()
            );
            saveOutboxEvent("BOOKING_CANCELLED", booking.getId(), cancelEvent);
            return;
        }

        if (booking.getSagaStatus() == SagaStatus.COMPENSATING
            && booking.getPendingRoomId() != null
            && booking.getPendingRoomId().equals(event.roomId())) {
            booking.clearPendingModify();
            booking.setStatus(BookingStatus.FAILED);
            booking.setSagaStatus(SagaStatus.MODIFY_FAILED);
            booking.setFailureReason("Modify failed");
            bookingRepository.save(booking);
            return;
        }

        if (booking.getSagaStatus() == SagaStatus.CANCEL_STARTED
            && booking.getRoomId().equals(event.roomId())) {
            log.info("Cancel failed after receiving event release room");
            log.info(booking.getStatus().toString());
            booking.setSagaStatus(SagaStatus.CANCEL_FAILED);
            booking.setFailureReason("Cancel failed");
            bookingRepository.save(booking);
        }
    }

    private void saveOutboxEvent(String eventType, Long bookingId, Object payload) {
        try {
            OutboxEvent outboxEvent = OutboxEvent.builder()
                .bookingId(bookingId)
                .createdAt(LocalDateTime.now())
                .status(OutboxStatus.PENDING)
                .eventType(eventType)
                .payload(objectMapper.writeValueAsString(payload))
                .build();
            outboxRepository.save(outboxEvent);
        } catch (JsonProcessingException e) {
            throw new GlobalException(e.getMessage());
        }
    }
}
