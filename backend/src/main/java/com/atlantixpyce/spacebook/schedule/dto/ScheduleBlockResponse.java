package com.atlantixpyce.spacebook.schedule.dto;

import com.atlantixpyce.spacebook.schedule.ScheduleBlock;
import java.time.Instant;

public record ScheduleBlockResponse(Long id, Long resourceId, String resourceName,
                                    Instant startAt, Instant endAt, String reason) {
    public static ScheduleBlockResponse from(ScheduleBlock b) {
        return new ScheduleBlockResponse(b.getId(), b.getResource().getId(), b.getResource().getName(),
                b.getStartAt(), b.getEndAt(), b.getReason());
    }
}
