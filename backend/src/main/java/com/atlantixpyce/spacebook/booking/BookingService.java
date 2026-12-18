package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.booking.dto.BookingResponse;
import com.atlantixpyce.spacebook.booking.dto.CreateBookingRequest;
import com.atlantixpyce.spacebook.common.BusinessRuleException;
import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.common.ForbiddenException;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.common.PostgresErrors;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockRepository;
import com.atlantixpyce.spacebook.security.AppUserPrincipal;
import com.atlantixpyce.spacebook.user.UserRepository;
import com.atlantixpyce.spacebook.common.OpeningHours;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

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
    private final OpeningHours openingHours;

    public BookingService(BookingRepository bookings, ResourceRepository resources,
                          ScheduleBlockRepository blocks, UserRepository users,
                          BookingRules rules, PriceCalculator prices, Clock clock, 
                          OpeningHours openingHours) {
        this.bookings = bookings;
        this.resources = resources;
        this.blocks = blocks;
        this.users = users;
        this.rules = rules;
        this.prices = prices;
        this.clock = clock;
        this.openingHours = openingHours;
    }

    @Transactional
    public BookingResponse create(Long userId, CreateBookingRequest req) {
        Instant now = clock.instant();

        // Reglas que no dependen de la base de datos
        rules.validateNewBooking(req.startAt(), req.endAt(), now);

        // Comprobación de horario de apertura
        if (!openingHours.contains(req.startAt(), req.endAt())) {
            throw new BusinessRuleException("OUTSIDE_OPENING_HOURS",
                    "Bookings must be within opening hours");
        }

        // Bloqueo pesimista
        Resource resource = resources.findByIdForUpdate(req.resourceId())
                .orElseThrow(() -> new NotFoundException("Resource " + req.resourceId() + " not found"));

        // Estado del recurso y bloqueos del administrador
        if (!resource.isActive()) {
            throw new ConflictException("RESOURCE_INACTIVE", "Resource is not available for booking");
        }
        if (blocks.existsOverlapping(resource.getId(), req.startAt(), req.endAt())) {
            throw new ConflictException("SLOT_BLOCKED", "The selected time is blocked");
        }

        // Solapamiento con reservas activas (fiable gracias al bloqueo del paso 2)
        if (bookings.existsOverlapping(resource.getId(), req.startAt(), req.endAt(), BookingStatus.ACTIVE)) {
            throw new ConflictException("BOOKING_CONFLICT", "The selected time is already booked");
        }

        // El precio se calcula siempre en el servidor
        BigDecimal price = prices.calculate(resource.getHourlyRate(), req.startAt(), req.endAt());

        Booking booking = Booking.pending(resource, users.getReferenceById(userId),
                req.startAt(), req.endAt(), price, now, HOLD);

        // Red de seguridad: la restricción EXCLUDE de PostgreSQL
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

    @Transactional
    public BookingResponse confirm(Long bookingId, AppUserPrincipal user) {
        Booking booking = loadForUpdate(bookingId);
        if (!booking.isOwnedBy(user.id())) {
            throw new ForbiddenException("You can only confirm your own bookings");
        }
        booking.confirm(clock.instant());
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse cancel(Long bookingId, AppUserPrincipal user, String reason) {
        Booking booking = loadForUpdate(bookingId);
        boolean owner = booking.isOwnedBy(user.id());

        if (!owner && !user.isAdmin()) {
            throw new ForbiddenException("You can only cancel your own bookings");
        }
        if (!owner && (reason == null || reason.isBlank())) {
            throw new BusinessRuleException("REASON_REQUIRED",
                    "Admins must give a reason when cancelling another user's booking");
        }
        booking.cancel(reason, clock.instant(), user.isAdmin());
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> findMine(Long userId) {
        return bookings.findAllByUserWithResource(userId).stream()
                .map(BookingResponse::from)
                .toList();
    }

    private Booking loadForUpdate(Long id) {
        return bookings.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }
}