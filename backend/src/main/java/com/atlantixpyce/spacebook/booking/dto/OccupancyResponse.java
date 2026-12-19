package com.atlantixpyce.spacebook.booking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OccupancyResponse(LocalDate from, LocalDate to, List<ResourceOccupancy> resources) {

    public record ResourceOccupancy(Long resourceId, String resourceName, boolean active, int bookings,
                                    long openMinutes, long blockedMinutes, long bookedMinutes,
                                    BigDecimal occupancyPercent) {}
}
