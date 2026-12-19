package com.atlantixpyce.spacebook.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.atlantixpyce.spacebook.booking.dto.BookingResponse;
import com.atlantixpyce.spacebook.booking.dto.CreateBookingRequest;
import com.atlantixpyce.spacebook.common.BusinessRuleException;
import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.common.ForbiddenException;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.common.OpeningHours;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockRepository;
import com.atlantixpyce.spacebook.security.AppUserPrincipal;
import com.atlantixpyce.spacebook.user.Role;
import com.atlantixpyce.spacebook.user.User;
import com.atlantixpyce.spacebook.user.UserRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");
    private static final Instant START = Instant.parse("2027-01-15T10:00:00Z");
    private static final Instant END = Instant.parse("2027-01-15T11:00:00Z");
    private static final long RESOURCE_ID = 1L;
    private static final long BOOKING_ID = 7L;

    private static final AppUserPrincipal OWNER = principal(2L, Role.ROLE_USER);
    private static final AppUserPrincipal OTHER_USER = principal(3L, Role.ROLE_USER);
    private static final AppUserPrincipal ADMIN = principal(1L, Role.ROLE_ADMIN);

    @Mock private BookingRepository bookings;
    @Mock private ResourceRepository resources;
    @Mock private ScheduleBlockRepository blocks;
    @Mock private UserRepository users;
    @Mock private Resource resource;
    @Mock private User user;

    private BookingService service;

    @BeforeEach
    void setUp() {
        OpeningHours hours = new OpeningHours(ZoneId.of("Europe/Madrid"), LocalTime.of(8, 0), LocalTime.of(22, 0));
        // Las reglas y el precio son lógica pura: se usan de verdad, solo se simula la base de datos
        service = new BookingService(bookings, resources, blocks, users, new BookingRules(),
                new PriceCalculator(), Clock.fixed(NOW, ZoneOffset.UTC), hours);

        lenient().when(resource.getId()).thenReturn(RESOURCE_ID);
        lenient().when(resource.isActive()).thenReturn(true);
        lenient().when(resource.getHourlyRate()).thenReturn(new BigDecimal("25.00"));
        lenient().when(user.getId()).thenReturn(OWNER.id());
    }

    @Nested
    @DisplayName("create")
    class Create {

        private final CreateBookingRequest request = new CreateBookingRequest(RESOURCE_ID, START, END);

        @Test
        void createsPendingBookingWithServerSidePrice() {
            givenResourceExists();
            when(users.getReferenceById(OWNER.id())).thenReturn(user);

            BookingResponse response = service.create(OWNER.id(), request);

            assertThat(response.status()).isEqualTo(BookingStatus.PENDING);
            assertThat(response.totalPrice()).isEqualByComparingTo("25.00");
            assertThat(response.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
            verify(bookings).saveAndFlush(any(Booking.class));
        }

        @Test
        void locksTheResourceBeforeCheckingOverlaps() {
            givenResourceExists();

            service.create(OWNER.id(), request);

            InOrder order = inOrder(resources, bookings);
            order.verify(resources).findByIdForUpdate(RESOURCE_ID);
            order.verify(bookings).existsOverlapping(RESOURCE_ID, START, END, BookingStatus.ACTIVE);
            order.verify(bookings).saveAndFlush(any(Booking.class));
        }

        @Test
        void rejectsOverlappingBooking() {
            givenResourceExists();
            when(bookings.existsOverlapping(RESOURCE_ID, START, END, BookingStatus.ACTIVE)).thenReturn(true);

            assertConflict("BOOKING_CONFLICT");
            verify(bookings, never()).saveAndFlush(any());
        }

        @Test
        void rejectsSlotBlockedByAdmin() {
            givenResourceExists();
            when(blocks.existsOverlapping(RESOURCE_ID, START, END)).thenReturn(true);

            assertConflict("SLOT_BLOCKED");
            verify(bookings, never()).saveAndFlush(any());
        }

        @Test
        void rejectsInactiveResource() {
            givenResourceExists();
            when(resource.isActive()).thenReturn(false);

            assertConflict("RESOURCE_INACTIVE");
            verify(bookings, never()).saveAndFlush(any());
        }

        @Test
        void rejectsUnknownResource() {
            when(resources.findByIdForUpdate(RESOURCE_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(OWNER.id(), request)).isInstanceOf(NotFoundException.class);
        }

        @Test
        void rejectsBookingOutsideOpeningHoursWithoutTouchingTheDatabase() {
            CreateBookingRequest early = new CreateBookingRequest(RESOURCE_ID,
                    Instant.parse("2027-01-15T06:00:00Z"), Instant.parse("2027-01-15T07:00:00Z"));

            assertThatThrownBy(() -> service.create(OWNER.id(), early))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasFieldOrPropertyWithValue("code", "OUTSIDE_OPENING_HOURS");
            verifyNoInteractions(resources, bookings);
        }

        @Test
        void translatesExclusionConstraintViolationToConflict() {
            givenResourceExists();
            when(bookings.saveAndFlush(any())).thenThrow(integrityViolation("23P01"));

            assertConflict("BOOKING_CONFLICT");
        }

        @Test
        void doesNotHideOtherIntegrityViolations() {
            givenResourceExists();
            DataIntegrityViolationException foreignKeyViolation = integrityViolation("23503");
            when(bookings.saveAndFlush(any())).thenThrow(foreignKeyViolation);

            assertThatThrownBy(() -> service.create(OWNER.id(), request)).isSameAs(foreignKeyViolation);
        }

        private void givenResourceExists() {
            when(resources.findByIdForUpdate(RESOURCE_ID)).thenReturn(Optional.of(resource));
        }

        private void assertConflict(String expectedCode) {
            assertThatThrownBy(() -> service.create(OWNER.id(), request))
                    .isInstanceOf(ConflictException.class)
                    .hasFieldOrPropertyWithValue("code", expectedCode);
        }

        private DataIntegrityViolationException integrityViolation(String sqlState) {
            return new DataIntegrityViolationException("violation", new SQLException("violation", sqlState));
        }
    }

    @Nested
    @DisplayName("confirm and cancel")
    class Lifecycle {

        private Booking booking;

        @BeforeEach
        void givenPendingBooking() {
            booking = Booking.pending(resource, user, START, END, new BigDecimal("25.00"), NOW, Duration.ofMinutes(15));
            lenient().when(bookings.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(booking));
        }

        @Test
        void ownerConfirms() {
            assertThat(service.confirm(BOOKING_ID, OWNER).status()).isEqualTo(BookingStatus.CONFIRMED);
        }

        @Test
        void nobodyElseCanConfirmNotEvenAnAdmin() {
            assertThatThrownBy(() -> service.confirm(BOOKING_ID, OTHER_USER)).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> service.confirm(BOOKING_ID, ADMIN)).isInstanceOf(ForbiddenException.class);
            assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        }

        @Test
        void ownerCancelsWithoutReason() {
            assertThat(service.cancel(BOOKING_ID, OWNER, null).status()).isEqualTo(BookingStatus.CANCELLED);
        }

        @Test
        void otherUserCannotCancel() {
            assertThatThrownBy(() -> service.cancel(BOOKING_ID, OTHER_USER, "reason"))
                    .isInstanceOf(ForbiddenException.class);
            assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        }

        @Test
        void adminMustGiveAReason() {
            assertThatThrownBy(() -> service.cancel(BOOKING_ID, ADMIN, "  "))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasFieldOrPropertyWithValue("code", "REASON_REQUIRED");
        }

        @Test
        void adminCancelsWithReason() {
            assertThat(service.cancel(BOOKING_ID, ADMIN, "Maintenance").status()).isEqualTo(BookingStatus.CANCELLED);
        }

        @Test
        void unknownBookingIsNotFound() {
            when(bookings.findByIdForUpdate(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.confirm(99L, OWNER)).isInstanceOf(NotFoundException.class);
        }
    }

    private static AppUserPrincipal principal(Long id, Role role) {
        return new AppUserPrincipal(id, "user" + id + "@spacebook.dev", null, role);
    }
}
