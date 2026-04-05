package com.Man10h.bookingservice.service;

import com.Man10h.bookingservice.model.request.CreateBookingRequest;
import com.Man10h.bookingservice.model.request.ModifyBookingRequest;
import com.Man10h.bookingservice.model.response.BookingResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BookingService {
    public void createBooking(String userId, CreateBookingRequest request);
    public Page<BookingResponse> getMyBookings(String userId, Pageable pageable);
    public BookingResponse getBookingById(Long id, String userId);
    public void deleteBooking(Long id);
    public String getSagaStatus(Long id);
    public void modifyBooking(String userId, Long bookingId, ModifyBookingRequest request);
    public void cancelBooking(String userId, Long bookingId);

}
