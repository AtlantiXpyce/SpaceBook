package com.atlantixpyce.spacebook.booking.dto;

import com.atlantixpyce.spacebook.booking.Booking;
import com.atlantixpyce.spacebook.booking.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record AdminBookingResponse(Long id, Long resourceId, String resourceName, String userEmail,
                                   Instant startAt, Instant endAt, BookingStatus status,
                                   BigDecimal totalPrice, String cancelReason) {
    public static AdminBookingResponse from(Booking b) {
        return new AdminBookingResponse(b.getId(), b.getResource().getId(), b.getResource().getName(),
                b.getUser().getEmail(), b.getStartAt(), b.getEndAt(), b.getStatus(),
                b.getTotalPrice(), b.getCancelReason());
    }
}
