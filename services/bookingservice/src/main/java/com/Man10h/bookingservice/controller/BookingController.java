package com.Man10h.bookingservice.controller;

import com.Man10h.bookingservice.model.request.CreateBookingRequest;
import com.Man10h.bookingservice.model.request.ModifyBookingRequest;
import com.Man10h.bookingservice.model.response.BookingResponse;
import com.Man10h.bookingservice.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;

    @GetMapping("/bookings/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_USER', 'SCOPE_booking.read')")
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable("id") Long id,
                                                          @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(bookingService.getBookingById(id, userId));
    }

    @GetMapping("/bookings/my")
    @PreAuthorize("hasAuthority('ROLE_USER')")
    public ResponseEntity<Page<BookingResponse>> getMyBookings(@AuthenticationPrincipal String userId,
                                                               @RequestParam(value = "page", defaultValue = "0") int page,
                                                               @RequestParam(value = "size", defaultValue = "10") int size){
        return ResponseEntity.ok(bookingService.getMyBookings(userId, PageRequest.of(page, size)));
    }

    @PostMapping("/bookings")
    @PreAuthorize("hasAuthority('ROLE_USER')")
    public ResponseEntity<?> createBooking(@RequestBody CreateBookingRequest request,
                                           @AuthenticationPrincipal String userId) {
        bookingService.createBooking(userId, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/bookings/{id}/modify")
    @PreAuthorize("hasAuthority('ROLE_USER')")
    public ResponseEntity<?> modifyBooking(@PathVariable("id") Long id,
                                           @RequestBody ModifyBookingRequest request,
                                           @AuthenticationPrincipal String userId) {
        bookingService.modifyBooking(userId, id, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/bookings/{id}/cancel")
    @PreAuthorize("hasAuthority('ROLE_USER')")
    public ResponseEntity<?> cancelBooking(@PathVariable("id") Long id,
                                           @AuthenticationPrincipal String userId) {
        bookingService.cancelBooking(userId, id);
        return ResponseEntity.ok().build();
    }
}
