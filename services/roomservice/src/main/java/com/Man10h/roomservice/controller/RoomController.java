package com.Man10h.roomservice.controller;

import com.Man10h.roomservice.model.request.CreateRoomRequest;
import com.Man10h.roomservice.model.request.SearchQuery;
import com.Man10h.roomservice.model.request.UpdateRoomRequest;
import com.Man10h.roomservice.model.response.RoomResponse;
import com.Man10h.roomservice.service.RoomService;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor

public class RoomController {
    private final RoomService roomService;

    @GetMapping("/rooms")
    public ResponseEntity<Page<RoomResponse>> findAllRooms(@RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(roomService.findAllRooms(PageRequest.of(page, size)));
    }

    @GetMapping("/rooms/{id}")
    public ResponseEntity<RoomResponse> findRoomById(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.findRoomById(id));
    }

    @PostMapping("/rooms/search")
    public ResponseEntity<Page<RoomResponse>> findRooms(@RequestBody SearchQuery searchQuery,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "10") int size){
        return ResponseEntity.ok(roomService.findRooms(searchQuery, PageRequest.of(page, size)));
    }

    @PostMapping("/rooms")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<?> createRoom(@RequestBody CreateRoomRequest request) {
        roomService.createRoom(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/rooms/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<?> updateRoom(@PathVariable Long id,
                                        @RequestBody UpdateRoomRequest request) {
        roomService.updateRoom(id, request);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/rooms/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<?> deleteRoom(@PathVariable Long id) {
        roomService.deleteRoomById(id);
        return ResponseEntity.ok().build();
    }



}
