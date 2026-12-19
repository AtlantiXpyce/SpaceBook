package com.atlantixpyce.spacebook.schedule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateScheduleBlockRequest(
        @NotNull Long resourceId,
        @NotNull Instant startAt,
        @NotNull Instant endAt,
        @NotBlank @Size(max = 255) String reason) {}
