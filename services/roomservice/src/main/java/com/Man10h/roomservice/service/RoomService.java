package com.Man10h.roomservice.service;

import com.Man10h.roomservice.model.event.CancelBookingEvent;
import com.Man10h.roomservice.model.event.CreateBookingEvent;
import com.Man10h.roomservice.model.event.ModifyBookingEvent;
import com.Man10h.roomservice.model.request.CreateRoomRequest;
import com.Man10h.roomservice.model.request.SearchQuery;
import com.Man10h.roomservice.model.request.UpdateRoomRequest;
import com.Man10h.roomservice.model.response.RoomResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface RoomService {
    public void createRoom(CreateRoomRequest request);
    public Page<RoomResponse> findRooms(SearchQuery searchQuery, Pageable pageable);
    public Page<RoomResponse> findAllRooms(Pageable pageable);
    public RoomResponse findRoomById(Long id);
    public void updateRoom(Long id, UpdateRoomRequest request);
    public void deleteRoomById(Long id);
    public void reserveRoom(CreateBookingEvent event);
    public void reserveRoomForModify(ModifyBookingEvent event);
    public void releaseRoom(CancelBookingEvent event);
}
