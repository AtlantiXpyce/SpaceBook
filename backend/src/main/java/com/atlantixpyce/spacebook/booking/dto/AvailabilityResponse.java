package com.atlantixpyce.spacebook.booking.dto;

import com.atlantixpyce.spacebook.booking.SlotStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(Long resourceId, LocalDate date, String zone, List<Slot> slots) {
    public record Slot(Instant startAt, Instant endAt, SlotStatus status) {}
}