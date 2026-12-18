package com.atlantixpyce.spacebook.booking.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record CreateBookingRequest(
        @NotNull Long resourceId,
        @NotNull Instant startAt,
        @NotNull Instant endAt) {}