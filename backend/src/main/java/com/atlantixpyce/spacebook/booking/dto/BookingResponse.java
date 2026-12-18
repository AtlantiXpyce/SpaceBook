package com.atlantixpyce.spacebook.booking.dto;

import com.atlantixpyce.spacebook.booking.Booking;
import com.atlantixpyce.spacebook.booking.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(Long id, Long resourceId, String resourceName,
                              Instant startAt, Instant endAt, BookingStatus status,
                              BigDecimal totalPrice, Instant expiresAt) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getResource().getId(), b.getResource().getName(),
                b.getStartAt(), b.getEndAt(), b.getStatus(), b.getTotalPrice(), b.getExpiresAt());
    }
}