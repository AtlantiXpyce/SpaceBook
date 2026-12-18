package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.booking.dto.AvailabilityResponse;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.common.OpeningHours;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.ScheduleBlock;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockRepository;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityService {

    private final ResourceRepository resources;
    private final BookingRepository bookings;
    private final ScheduleBlockRepository blocks;
    private final OpeningHours hours;
    private final Clock clock;

    public AvailabilityService(ResourceRepository resources, BookingRepository bookings,
                               ScheduleBlockRepository blocks, OpeningHours hours, Clock clock) {
        this.resources = resources;
        this.bookings = bookings;
        this.blocks = blocks;
        this.hours = hours;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse forDay(Long resourceId, LocalDate date) {
        resources.findById(resourceId)
                .filter(r -> r.isActive())
                .orElseThrow(() -> new NotFoundException("Resource " + resourceId + " not found"));

        Instant from = hours.opening(date);
        Instant to = hours.closing(date);
        Instant now = clock.instant();

        // Dos consultas para todo el día, no una por franja
        List<Booking> active = bookings.findOverlapping(resourceId, from, to, BookingStatus.ACTIVE);
        List<ScheduleBlock> blocked = blocks.findOverlapping(resourceId, from, to);

        List<AvailabilityResponse.Slot> slots = new ArrayList<>();
        for (Instant s = from; s.isBefore(to); s = s.plus(BookingRules.SLOT)) {
            Instant e = s.plus(BookingRules.SLOT);
            slots.add(new AvailabilityResponse.Slot(s, e, statusOf(s, e, now, active, blocked)));
        }
        return new AvailabilityResponse(resourceId, date, hours.zone().getId(), slots);
    }

    private SlotStatus statusOf(Instant s, Instant e, Instant now,
                                List<Booking> active, List<ScheduleBlock> blocked) {
        if (blocked.stream().anyMatch(b -> b.getStartAt().isBefore(e) && b.getEndAt().isAfter(s))) {
            return SlotStatus.BLOCKED;
        }
        if (active.stream().anyMatch(b -> b.getStartAt().isBefore(e) && b.getEndAt().isAfter(s))) {
            return SlotStatus.BOOKED;
        }
        return s.isBefore(now) ? SlotStatus.PAST : SlotStatus.FREE;
    }
}