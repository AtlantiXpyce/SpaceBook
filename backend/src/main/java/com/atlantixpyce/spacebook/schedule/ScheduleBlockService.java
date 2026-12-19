package com.atlantixpyce.spacebook.schedule;

import com.atlantixpyce.spacebook.booking.BookingRepository;
import com.atlantixpyce.spacebook.booking.BookingStatus;
import com.atlantixpyce.spacebook.common.BusinessRuleException;
import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.common.DateRange;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.common.OpeningHours;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.dto.CreateScheduleBlockRequest;
import com.atlantixpyce.spacebook.schedule.dto.ScheduleBlockResponse;
import com.atlantixpyce.spacebook.user.UserRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleBlockService {

    private final ScheduleBlockRepository blocks;
    private final BookingRepository bookings;
    private final ResourceRepository resources;
    private final UserRepository users;
    private final OpeningHours hours;
    private final Clock clock;

    public ScheduleBlockService(ScheduleBlockRepository blocks, BookingRepository bookings,
                                ResourceRepository resources, UserRepository users,
                                OpeningHours hours, Clock clock) {
        this.blocks = blocks;
        this.bookings = bookings;
        this.resources = resources;
        this.users = users;
        this.hours = hours;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ScheduleBlockResponse> findInRange(LocalDate from, LocalDate to) {
        DateRange range = DateRange.of(from, to, hours.zone());
        return blocks.findAllInRange(range.start(), range.end()).stream()
                .map(ScheduleBlockResponse::from).toList();
    }

    @Transactional
    public ScheduleBlockResponse create(Long adminId, CreateScheduleBlockRequest req) {
        if (!req.startAt().isBefore(req.endAt())) {
            throw new BusinessRuleException("INVALID_RANGE", "startAt must be before endAt");
        }
        if (!req.endAt().isAfter(clock.instant())) {
            throw new BusinessRuleException("IN_THE_PAST", "Cannot block a time that has already passed");
        }

        // Mismo bloqueo que al reservar: una reserva y un bloqueo simultáneos no pueden cruzarse
        Resource resource = resources.findByIdForUpdate(req.resourceId())
                .orElseThrow(() -> new NotFoundException("Resource " + req.resourceId() + " not found"));

        if (bookings.existsOverlapping(resource.getId(), req.startAt(), req.endAt(), BookingStatus.ACTIVE)) {
            throw new ConflictException("BLOCK_OVERLAPS_BOOKINGS",
                    "There are active bookings in that range; cancel them first");
        }
        if (blocks.existsOverlapping(resource.getId(), req.startAt(), req.endAt())) {
            throw new ConflictException("BLOCK_OVERLAPS_BLOCK", "That range is already blocked");
        }

        ScheduleBlock block = blocks.save(ScheduleBlock.create(resource, req.startAt(), req.endAt(),
                req.reason().trim(), users.getReferenceById(adminId)));
        return ScheduleBlockResponse.from(block);
    }

    @Transactional
    public void delete(Long id) {
        ScheduleBlock block = blocks.findById(id)
                .orElseThrow(() -> new NotFoundException("Schedule block " + id + " not found"));
        blocks.delete(block);
    }
}
