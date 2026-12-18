package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.booking.dto.BookingResponse;
import com.atlantixpyce.spacebook.booking.dto.CreateBookingRequest;
import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.common.PostgresErrors;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockRepository;
import com.atlantixpyce.spacebook.user.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private static final Duration HOLD = Duration.ofMinutes(15);

    private final BookingRepository bookings;
    private final ResourceRepository resources;
    private final ScheduleBlockRepository blocks;
    private final UserRepository users;
    private final BookingRules rules;
    private final PriceCalculator prices;
    private final Clock clock;

    public BookingService(BookingRepository bookings, ResourceRepository resources,
                          ScheduleBlockRepository blocks, UserRepository users,
                          BookingRules rules, PriceCalculator prices, Clock clock) {
        this.bookings = bookings;
        this.resources = resources;
        this.blocks = blocks;
        this.users = users;
        this.rules = rules;
        this.prices = prices;
        this.clock = clock;
    }

    @Transactional
    public BookingResponse create(Long userId, CreateBookingRequest req) {
        Instant now = clock.instant();

        // 1. Reglas que no dependen de la base de datos
        rules.validateNewBooking(req.startAt(), req.endAt(), now);

        // 2. Bloqueo pesimista
        Resource resource = resources.findByIdForUpdate(req.resourceId())
                .orElseThrow(() -> new NotFoundException("Resource " + req.resourceId() + " not found"));

        // 3. Estado del recurso y bloqueos del administrador
        if (!resource.isActive()) {
            throw new ConflictException("RESOURCE_INACTIVE", "Resource is not available for booking");
        }
        if (blocks.existsOverlapping(resource.getId(), req.startAt(), req.endAt())) {
            throw new ConflictException("SLOT_BLOCKED", "The selected time is blocked");
        }

        // 4. Solapamiento con reservas activas (fiable gracias al bloqueo del paso 2)
        if (bookings.existsOverlapping(resource.getId(), req.startAt(), req.endAt(), BookingStatus.ACTIVE)) {
            throw new ConflictException("BOOKING_CONFLICT", "The selected time is already booked");
        }

        // 5. El precio se calcula siempre en el servidor
        BigDecimal price = prices.calculate(resource.getHourlyRate(), req.startAt(), req.endAt());

        Booking booking = Booking.pending(resource, users.getReferenceById(userId),
                req.startAt(), req.endAt(), price, now, HOLD);

        // 6. Red de seguridad: la restricción EXCLUDE de PostgreSQL
        try {
            bookings.saveAndFlush(booking);
        } catch (DataIntegrityViolationException ex) {
            if (PostgresErrors.isExclusionViolation(ex)) {
                throw new ConflictException("BOOKING_CONFLICT", "The selected time is already booked");
            }
            throw ex;
        }
        return BookingResponse.from(booking);
    }
}