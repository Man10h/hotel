package com.Man10h.roomservice.service.impl;

import com.Man10h.roomservice.exceptions.AlreadyReservedException;
import com.Man10h.roomservice.exceptions.GlobalException;
import com.Man10h.roomservice.exceptions.RoomNotFoundException;
import com.Man10h.roomservice.kafka.producer.RoomEventProducer;
import com.Man10h.roomservice.model.entity.Image;
import com.Man10h.roomservice.model.entity.ProcessedEvent;
import com.Man10h.roomservice.model.entity.ReservationStatus;
import com.Man10h.roomservice.model.entity.Room;
import com.Man10h.roomservice.model.entity.RoomReservation;
import com.Man10h.roomservice.model.entity.RoomStatus;
import com.Man10h.roomservice.model.entity.RoomType;
import com.Man10h.roomservice.model.event.CancelBookingEvent;
import com.Man10h.roomservice.model.event.CreateBookingEvent;
import com.Man10h.roomservice.model.event.ModifyBookingEvent;
import com.Man10h.roomservice.model.event.RoomReleaseFailedEvent;
import com.Man10h.roomservice.model.event.RoomReleasedEvent;
import com.Man10h.roomservice.model.event.RoomReserveFailedEvent;
import com.Man10h.roomservice.model.event.RoomReservedEvent;
import com.Man10h.roomservice.model.request.CreateRoomRequest;
import com.Man10h.roomservice.model.request.SearchQuery;
import com.Man10h.roomservice.model.request.UpdateRoomRequest;
import com.Man10h.roomservice.model.response.RoomResponse;
import com.Man10h.roomservice.repository.ImageRepository;
import com.Man10h.roomservice.repository.ProcessedEventRepository;
import com.Man10h.roomservice.repository.RoomRepository;
import com.Man10h.roomservice.repository.RoomReservationRepository;
import com.Man10h.roomservice.service.RoomService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {
    private final RoomRepository roomRepository;
    private final ImageRepository imageRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final RoomReservationRepository roomReservationRepository;
    private final RoomEventProducer roomEventProducer;

    public RoomResponse convertToResponse(Room room) {
        List<String> url = new ArrayList<>();
        for(Image image: room.getImages()) {
            url.add(image.getUrl());
        }

        return new RoomResponse(
            room.getId(),
            room.getRoomNumber(),
            room.getPricePerNight(),
            room.getFloor(),
            room.getDescription(),
            room.getRoomType().name(),
            room.getRoomStatus().name(),
            room.getCreatedAt(),
            room.getUpdatedAt(),
            url
        );
    }

    @Transactional
    public void createRoom(CreateRoomRequest request) {
        Room room = Room.builder()
            .floor(request.floor())
            .roomNumber(request.roomNumber())
            .description(request.description())
            .pricePerNight(request.pricePerNight())
            .roomType(RoomType.valueOf(request.roomType()))
            .roomStatus(RoomStatus.AVAILABLE)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

        roomRepository.save(room);

        for(String url: request.url()) {
            Image image = Image.builder()
                .url(url)
                .room(room)
                .build();
            imageRepository.save(image);
        }

    }

    @Override
    public Page<RoomResponse> findRooms(SearchQuery searchQuery, Pageable pageable) {
        return roomRepository.findRooms(
            searchQuery.roomNumber(),
            searchQuery.pricePerNight(),
            searchQuery.floor(),
                (searchQuery.roomType() == null || searchQuery.roomType().isEmpty() || searchQuery.roomType().isBlank()) ? null :  RoomType.valueOf(searchQuery.roomType()),
            RoomStatus.AVAILABLE,
            pageable
            )
            .map(this::convertToResponse);
    }

    @Override
    public Page<RoomResponse> findAllRooms(Pageable pageable) {
        return roomRepository.findBy(pageable)
            .map(this::convertToResponse);
    }

    @Override
    public RoomResponse findRoomById(Long id) {
        return roomRepository.findById(id)
            .map(this::convertToResponse)
            .orElseThrow(() -> new RoomNotFoundException("Room not found"));
    }

    @Transactional
    public void updateRoom(Long id, UpdateRoomRequest request) {
        Optional<Room> optional = roomRepository.findById(id);
        if(optional.isEmpty()){
            throw new RoomNotFoundException("Room not found");
        }
        Room room = optional.get();

        if(request.roomNumber() != null && !request.roomNumber().isEmpty()){
            room.setRoomNumber(request.roomNumber());
        }
        if(request.description() != null && !request.description().isEmpty()){
            room.setDescription(request.description());
        }
        if(request.roomType() != null && !request.roomType().isEmpty()){
            room.setRoomType(RoomType.valueOf(request.roomType()));
        }
        if(request.floor() != null && request.floor() > 0){
            room.setFloor(request.floor());
        }
        if(request.pricePerNight() != null && request.pricePerNight() > 0){
            room.setPricePerNight(request.pricePerNight());
        }
        roomRepository.save(room);
    }

    @Transactional
    public void deleteRoomById(Long id) {
        try{
            Optional<Room> optional = roomRepository.findById(id);
            if(optional.isEmpty()){
                throw new RoomNotFoundException("Room not found");
            }
            Room room = optional.get();
            if(!room.getRoomStatus().equals(RoomStatus.RESERVED)) {
                throw new IllegalStateException("Room is not reserved");
            }
            roomRepository.delete(optional.get());
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @Transactional
    public void reserveRoom(CreateBookingEvent event) {
        if(processedEventRepository.existsByEventId(event.eventId())){
            throw new AlreadyReservedException("Processed event already exists");
        }
        log.info("Processing reserved room not exists");
        Long bookingId = event.bookingId();
        Long roomId = event.roomId();

        Optional<RoomReservation> optional =
            roomReservationRepository.findByBookingIdAndStatus(bookingId, ReservationStatus.ACTIVE);

        if(optional.isEmpty()){
            log.info("Room reservation active not exists.");
            Optional<Room> optionalRoom = roomRepository.findByIdForUpdate(roomId);
            if(optionalRoom.isEmpty()){
                throw new RoomNotFoundException("Room not found");
            }
            Room room = optionalRoom.get();
            log.info("ROOM RESERVED: " + room.getRoomNumber());
            if(!room.isAvailable()){
                roomEventProducer.publishRoomReserveFailed(
                    new RoomReserveFailedEvent(
                        UUID.randomUUID().toString(),
                        roomId,
                        bookingId
                    )
                );
                log.info("Room reserve failed event publish");
                return;
            }
            room.reserve();
            roomRepository.save(room);

            RoomReservation reservation = RoomReservation.builder()
                .bookingId(bookingId)
                .roomId(roomId)
                .status(ReservationStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .build();
            roomReservationRepository.save(reservation);
            log.info("Room reservation saved");

            ProcessedEvent processedEvent = ProcessedEvent.builder()
                .eventType("BOOKING_CREATED")
                .createdAt(LocalDateTime.now())
                .eventId(event.eventId())
                .build();
            processedEventRepository.save(processedEvent);
            log.info("Processed event saved");

            roomEventProducer.publishRoomReserved(
                new RoomReservedEvent(
                    UUID.randomUUID().toString(),
                    roomId,
                    bookingId
                )
            );
            log.info("Room reserve event published");
        }
        else {
            roomEventProducer.publishRoomReserved(
                new RoomReservedEvent(
                    UUID.randomUUID().toString(),
                    roomId,
                    bookingId
                )
            );
            log.info("Room reserve event publish");

            ProcessedEvent processedEvent = ProcessedEvent.builder()
                .eventType("BOOKING_CREATED")
                .createdAt(LocalDateTime.now())
                .eventId(event.eventId())
                .build();
            processedEventRepository.save(processedEvent);
            log.info("Processed event saved");

            throw new AlreadyReservedException("Already reserved");
        }
    }

    @Transactional
    public void reserveRoomForModify(ModifyBookingEvent event) {
        if(processedEventRepository.existsByEventId(event.eventId())){
            throw new AlreadyReservedException("Processed event already exists");
        }

        Optional<RoomReservation> optional =
            roomReservationRepository.findByBookingIdAndRoomIdAndStatus(
                event.bookingId(),
                event.newRoomId(),
                ReservationStatus.ACTIVE
            );

        if(optional.isPresent()) {
            ProcessedEvent processedEvent = ProcessedEvent.builder()
                .eventType("BOOKING_MODIFY_STARTED")
                .createdAt(LocalDateTime.now())
                .eventId(event.eventId())
                .build();
            processedEventRepository.save(processedEvent);

            roomEventProducer.publishRoomReserved(
                new RoomReservedEvent(
                    UUID.randomUUID().toString(),
                    event.newRoomId(),
                    event.bookingId()
                )
            );
            return;
        }

        Optional<Room> optionalRoom = roomRepository.findByIdForUpdate(event.newRoomId());
        if(optionalRoom.isEmpty()){
            roomEventProducer.publishRoomReserveFailed(
                new RoomReserveFailedEvent(
                    UUID.randomUUID().toString(),
                    event.newRoomId(),
                    event.bookingId()
                )
            );
            return;
        }

        Room room = optionalRoom.get();
        if(!room.isAvailable()){
            roomEventProducer.publishRoomReserveFailed(
                new RoomReserveFailedEvent(
                    UUID.randomUUID().toString(),
                    event.newRoomId(),
                    event.bookingId()
                )
            );
            return;
        }

        room.reserve();
        roomRepository.save(room);

        RoomReservation reservation = RoomReservation.builder()
            .bookingId(event.bookingId())
            .roomId(event.newRoomId())
            .status(ReservationStatus.ACTIVE)
            .createdAt(LocalDateTime.now())
            .build();
        roomReservationRepository.save(reservation);

        ProcessedEvent processedEvent = ProcessedEvent.builder()
            .eventType("BOOKING_MODIFY_STARTED")
            .createdAt(LocalDateTime.now())
            .eventId(event.eventId())
            .build();
        processedEventRepository.save(processedEvent);

        roomEventProducer.publishRoomReserved(
            new RoomReservedEvent(
                UUID.randomUUID().toString(),
                event.newRoomId(),
                event.bookingId()
            )
        );
    }

    @Transactional
    public void releaseRoom(CancelBookingEvent event) {
        if(processedEventRepository.existsByEventId(event.eventId())){
            throw new AlreadyReservedException("Processed event already exists");
        }

        Optional<RoomReservation> optional =
            roomReservationRepository.findByBookingIdAndRoomIdAndStatus(
                event.bookingId(),
                event.roomId(),
                ReservationStatus.ACTIVE
            );
        if(optional.isEmpty()){
            ProcessedEvent processedEvent = ProcessedEvent.builder()
                .eventType("BOOKING_CANCELLED")
                .createdAt(LocalDateTime.now())
                .eventId(event.eventId())
                .build();
            processedEventRepository.save(processedEvent);
            roomEventProducer.publishRoomReleased(
                new RoomReleasedEvent(
                    UUID.randomUUID().toString(),
                    event.roomId(),
                    event.bookingId()
                )
            );
        }
        else {
            try{
                RoomReservation reservation = optional.get();

                Optional<Room> optionalRoom = roomRepository.findByIdForUpdate(event.roomId());
                if(optionalRoom.isEmpty()){
                    throw new RoomNotFoundException("Room not found");
                }

                Room room = optionalRoom.get();
                room.release();
                roomRepository.save(room);

                reservation.setStatus(ReservationStatus.RELEASED);
                roomReservationRepository.save(reservation);

                ProcessedEvent processedEvent = ProcessedEvent.builder()
                    .eventType("BOOKING_CANCELLED")
                    .createdAt(LocalDateTime.now())
                    .eventId(event.eventId())
                    .build();
                processedEventRepository.save(processedEvent);

                roomEventProducer.publishRoomReleased(
                    new RoomReleasedEvent(
                        UUID.randomUUID().toString(),
                        event.roomId(),
                        event.bookingId()
                    )
                );
            } catch (Exception e) {
                roomEventProducer.publishRoomReleaseFailed(
                    new RoomReleaseFailedEvent(
                        UUID.randomUUID().toString(),
                        event.roomId(),
                        event.bookingId()
                    )
                );
            }
        }
    }
}
