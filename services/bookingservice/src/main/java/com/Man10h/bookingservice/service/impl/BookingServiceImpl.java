package com.Man10h.bookingservice.service.impl;

import com.Man10h.bookingservice.exception.BookingNotFoundException;
import com.Man10h.bookingservice.exception.GlobalException;
import com.Man10h.bookingservice.model.entity.*;
import com.Man10h.bookingservice.model.event.CancelBookingEvent;
import com.Man10h.bookingservice.model.event.CreateBookingEvent;
import com.Man10h.bookingservice.model.event.ModifyBookingEvent;
import com.Man10h.bookingservice.model.request.CreateBookingRequest;
import com.Man10h.bookingservice.model.request.ModifyBookingRequest;
import com.Man10h.bookingservice.model.response.BookingResponse;
import com.Man10h.bookingservice.model.response.RoomResponse;
import com.Man10h.bookingservice.repository.BookingRepository;
import com.Man10h.bookingservice.repository.OutboxRepository;
import com.Man10h.bookingservice.service.BookingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {
    private final OutboxRepository outboxRepository;
    @Value("${roomservice.url}")
    private String roomServiceUrl;


    private final BookingRepository bookingRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private void saveOutboxEvent(String eventType, Long bookingId, Object payload) {
        try {
            OutboxEvent outboxEvent = OutboxEvent.builder()
                .bookingId(bookingId)
                .eventType(eventType)
                .retryCount(0)
                .createdAt(LocalDateTime.now())
                .payload(objectMapper.writeValueAsString(payload))
                .status(OutboxStatus.PENDING)
                .build();

            outboxRepository.save(outboxEvent);
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    public BookingResponse toResponse(Booking booking, RoomResponse roomResponse) {
        return new BookingResponse(
            booking.getId(),
            booking.getUserId(),
            roomResponse,
            booking.getCheckInDate(),
            booking.getCheckOutDate(),
            booking.getTotalPrice(),
            booking.getStatus().name(),
            booking.getSagaStatus().name(),
            booking.getFailureReason(),
            booking.getCreatedAt(),
            booking.getUpdatedAt()
        );
    }

    public RoomResponse getRoomById(Long roomId) {
        String url = roomServiceUrl + "/rooms/" + roomId;
        log.info("URL: " + url);

//        ResponseEntity<RoomResponse> response = restTemplate.getForEntity(url, RoomResponse.class);

        ResponseEntity<RoomResponse> response = restTemplate.
            exchange(url, HttpMethod.GET, null, RoomResponse.class);


        if(response.getStatusCode().is2xxSuccessful()) {
            log.info("BODY: " + response.getBody());
            return response.getBody();
        }

        throw new GlobalException("Failed to call room service");
    }

    @CircuitBreaker(name = "roomservice", fallbackMethod = "createBookingFallback")
    @Retry(name = "roomservice", fallbackMethod = "createBookingFallback")
    @Transactional
    public void createBooking(String userId, CreateBookingRequest request) {
        try {
            long nights = ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate());

            RoomResponse roomResponse = getRoomById(request.getRoomId());
            double total = nights * roomResponse.pricePerNight();

            Booking booking = Booking.builder()
                .userId(userId)
                .roomId(request.getRoomId())
                .checkInDate(request.getCheckInDate())
                .checkOutDate(request.getCheckOutDate())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .status(BookingStatus.PENDING)
                .sagaStatus(SagaStatus.STARTED)
                .totalPrice(total)
                .build();

            bookingRepository.save(booking);

            CreateBookingEvent event = new CreateBookingEvent(
                booking.getId(),
                booking.getRoomId(),
                userId,
                booking.getCheckInDate(),
                booking.getCheckOutDate(),
                booking.getTotalPrice(),
                UUID.randomUUID().toString()
            );
            log.info("Create created booking event successfully");


            OutboxEvent outboxEvent = OutboxEvent.builder()
                .bookingId(booking.getId())
                .eventType("BOOKING_CREATED")
                .retryCount(0)
                .createdAt(LocalDateTime.now())
                .payload(objectMapper.writeValueAsString(event))
                .status(OutboxStatus.PENDING)
                .build();
            log.info("Saved created booking event successfully");

            outboxRepository.save(outboxEvent);
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @Override
    public Page<BookingResponse> getMyBookings(String userId, Pageable pageable) {
        return bookingRepository.findByUserId(userId, pageable)
            .map(booking -> toResponse(booking, null));
    }

    @Override
    @CircuitBreaker(name = "roomservice", fallbackMethod = "getBookingByIdFallback")
    @Retry(name = "roomservice", fallbackMethod = "getBookingByIdFallback")
    public BookingResponse getBookingById(Long id, String userId) {
        boolean hasServiceReadScope = hasServiceReadScope();
        return bookingRepository.findById(id)
            .map(booking -> {
                if(!hasServiceReadScope && !booking.getUserId().equals(userId)){
                    throw new IllegalArgumentException("You can't access this booking");
                }
                RoomResponse roomResponse = getRoomById(booking.getRoomId());
                return toResponse(booking, roomResponse);
            }).orElseThrow(() -> new BookingNotFoundException("Not found booking"))
            ;
    }

    @Transactional
    public void deleteBooking(Long id) {
        try{
            Optional<Booking> optional = bookingRepository.findById(id);
            if(optional.isEmpty()){
                throw new BookingNotFoundException("Not found booking");
            }
            Booking booking = optional.get();
            bookingRepository.delete(booking);
        } catch (Exception e) {
            throw new GlobalException("Failed to delete booking");
        }
    }

    @Override
    public String getSagaStatus(Long id) {
        return bookingRepository.findById(id)
            .map(booking -> {
                return booking.getSagaStatus().name();
            }).orElseThrow(() -> new BookingNotFoundException("Not found booking"))
            ;
    }

    @Override
    @CircuitBreaker(name = "roomservice", fallbackMethod = "modifyBookingFallback")
    @Retry(name = "roomservice", fallbackMethod = "modifyBookingFallback")
    @Transactional
    public void modifyBooking(String userId, Long bookingId, ModifyBookingRequest request) {
        Optional<Booking> optional = bookingRepository.findByUserIdAndId(userId, bookingId);
        if(optional.isEmpty()){
            throw new BookingNotFoundException("Not found booking");
        }

        Booking booking = optional.get();
        if(booking.getStatus() != BookingStatus.PENDING){
            throw new IllegalStateException("You can't modify booking");
        }

        long nights = ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate());
        RoomResponse roomResponse = getRoomById(request.getRoomId());

        booking.setPendingRoomId(request.getRoomId());
        booking.setPendingCheckInDate(request.getCheckInDate());
        booking.setPendingCheckOutDate(request.getCheckOutDate());
        booking.setPendingTotalPrice(nights * roomResponse.pricePerNight());
        booking.setSagaStatus(SagaStatus.MODIFY_STARTED);
        booking.setFailureReason(null);
        bookingRepository.save(booking);

        try {
            ModifyBookingEvent event = new ModifyBookingEvent(
                booking.getId(),
                booking.getRoomId(),
                request.getRoomId(),
                booking.getUserId(),
                request.getCheckInDate(),
                request.getCheckOutDate(),
                booking.getPendingTotalPrice(),
                UUID.randomUUID().toString()
            );

            saveOutboxEvent("BOOKING_MODIFY_STARTED", booking.getId(), event);
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @Override
    @Transactional
    public void cancelBooking(String userId, Long bookingId) {
        Optional<Booking> optional = bookingRepository.findByUserIdAndId(userId, bookingId);
        if(optional.isEmpty()){
            throw new BookingNotFoundException("Not found booking");
        }

        Booking booking = optional.get();
        if(booking.getStatus() == BookingStatus.CONFIRMED){
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Booking already confirmed");
        }
        if(booking.getStatus() != BookingStatus.PENDING){
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "You can't cancel booking");
        }

        booking.setSagaStatus(SagaStatus.CANCEL_STARTED);
        booking.setFailureReason(null);
        bookingRepository.save(booking);
        log.info("Booking cancel. Booking save. " + booking.getSagaStatus() +  booking.getStatus());

        CancelBookingEvent event = new CancelBookingEvent(
            booking.getId(),
            booking.getRoomId(),
            booking.getUserId(),
            UUID.randomUUID().toString()
        );

        saveOutboxEvent("BOOKING_CANCELLED", booking.getId(), event);
        log.info("Save message booking cancelled to outbox");
    }

    private void createBookingFallback(String userId, CreateBookingRequest request, Throwable throwable) {
        throw new GlobalException("Room service is unavailable");
    }

    private BookingResponse getBookingByIdFallback(Long id, String userId, Throwable throwable) {
        throw new GlobalException("Room service is unavailable");
    }

    private void modifyBookingFallback(String userId, Long bookingId, ModifyBookingRequest request, Throwable throwable) {
        throw new GlobalException("Room service is unavailable");
    }

    private boolean hasServiceReadScope() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }

        return authentication.getAuthorities().stream()
            .anyMatch(authority -> "SCOPE_booking.read".equals(authority.getAuthority()));
    }


}
