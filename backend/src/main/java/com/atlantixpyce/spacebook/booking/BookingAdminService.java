package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.booking.dto.AdminBookingResponse;
import com.atlantixpyce.spacebook.booking.dto.OccupancyResponse;
import com.atlantixpyce.spacebook.booking.dto.OccupancyResponse.ResourceOccupancy;
import com.atlantixpyce.spacebook.common.DateRange;
import com.atlantixpyce.spacebook.common.OpeningHours;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.ScheduleBlock;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingAdminService {

    private final BookingRepository bookings;
    private final ScheduleBlockRepository blocks;
    private final ResourceRepository resources;
    private final OpeningHours hours;

    public BookingAdminService(BookingRepository bookings, ScheduleBlockRepository blocks,
                               ResourceRepository resources, OpeningHours hours) {
        this.bookings = bookings;
        this.blocks = blocks;
        this.resources = resources;
        this.hours = hours;
    }

    @Transactional(readOnly = true)
    public List<AdminBookingResponse> findInRange(LocalDate from, LocalDate to) {
        DateRange range = DateRange.of(from, to, hours.zone());
        return bookings.findAllInRange(range.start(), range.end(), EnumSet.allOf(BookingStatus.class)).stream()
                .map(AdminBookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OccupancyResponse occupancy(LocalDate from, LocalDate to) {
        DateRange range = DateRange.of(from, to, hours.zone());

        List<Resource> all = resources.findAll(Sort.by("name"));
        Map<Long, List<Booking>> bookingsByResource =
                bookings.findAllInRange(range.start(), range.end(), BookingStatus.ACTIVE).stream()
                        .collect(Collectors.groupingBy(b -> b.getResource().getId()));
        Map<Long, List<ScheduleBlock>> blocksByResource =
                blocks.findAllInRange(range.start(), range.end()).stream()
                        .collect(Collectors.groupingBy(b -> b.getResource().getId()));

        return new OccupancyResponse(from, to, all.stream()
                .map(r -> occupancyOf(r, range, bookingsByResource.getOrDefault(r.getId(), List.of()),
                        blocksByResource.getOrDefault(r.getId(), List.of())))
                .toList());
    }

    private ResourceOccupancy occupancyOf(Resource resource, DateRange range,
                                          List<Booking> booked, List<ScheduleBlock> blocked) {
        long open = 0;
        long blockedMinutes = 0;
        for (LocalDate day = range.from(); !day.isAfter(range.to()); day = day.plusDays(1)) {
            Instant opening = hours.opening(day);
            Instant closing = hours.closing(day);
            open += Duration.between(opening, closing).toMinutes();
            for (ScheduleBlock block : blocked) {
                blockedMinutes += overlapMinutes(block.getStartAt(), block.getEndAt(), opening, closing);
            }
        }
        long bookedMinutes = booked.stream()
                .mapToLong(b -> Duration.between(b.getStartAt(), b.getEndAt()).toMinutes()).sum();

        return new ResourceOccupancy(resource.getId(), resource.getName(), resource.isActive(), booked.size(),
                open, blockedMinutes, bookedMinutes, percent(bookedMinutes, open - blockedMinutes));
    }

    private static long overlapMinutes(Instant start, Instant end, Instant opening, Instant closing) {
        Instant from = start.isAfter(opening) ? start : opening;
        Instant to = end.isBefore(closing) ? end : closing;
        return from.isBefore(to) ? Duration.between(from, to).toMinutes() : 0;
    }

    private static BigDecimal percent(long part, long total) {
        if (total <= 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return BigDecimal.valueOf(part * 100).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }
}
