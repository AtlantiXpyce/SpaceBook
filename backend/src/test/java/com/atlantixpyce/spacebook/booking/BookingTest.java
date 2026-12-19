package com.atlantixpyce.spacebook.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.user.User;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookingTest {

    private static final Instant NOW = Instant.parse("2027-01-15T08:00:00Z");
    private static final Instant START = Instant.parse("2027-01-15T12:00:00Z");
    private static final Instant CANCEL_DEADLINE = START.minus(Duration.ofHours(2));

    private Booking booking;

    @BeforeEach
    void setUp() {
        booking = Booking.pending(mock(Resource.class), mock(User.class), START, START.plusSeconds(3600),
                new BigDecimal("25.00"), NOW, Duration.ofMinutes(15));
    }

    @Test
    void newBookingIsPendingAndHeldForFifteenMinutes() {
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(booking.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
    }

    @Test
    void confirmClearsTheExpiration() {
        booking.confirm(NOW.plusSeconds(60));

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getExpiresAt()).isNull();
    }

    @Test
    void cannotConfirmOnceTheHoldHasExpired() {
        assertConflict(() -> booking.confirm(booking.getExpiresAt()), "BOOKING_EXPIRED");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void cannotConfirmTwice() {
        booking.confirm(NOW);

        assertConflict(() -> booking.confirm(NOW), "INVALID_STATE");
    }

    @Test
    void cannotCancelTwice() {
        booking.cancel(null, NOW, false);

        assertConflict(() -> booking.cancel(null, NOW, false), "INVALID_STATE");
    }

    @Test
    void userCanCancelConfirmedBookingUpToTwoHoursBefore() {
        booking.confirm(NOW);

        booking.cancel(null, CANCEL_DEADLINE, false);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void userCannotCancelConfirmedBookingAfterTheDeadline() {
        booking.confirm(NOW);

        assertConflict(() -> booking.cancel(null, CANCEL_DEADLINE.plusSeconds(1), false), "CANCELLATION_TOO_LATE");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void adminCanCancelConfirmedBookingAfterTheDeadline() {
        booking.confirm(NOW);

        booking.cancel("Maintenance", CANCEL_DEADLINE.plusSeconds(1), true);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    private static void assertConflict(Runnable action, String expectedCode) {
        assertThatThrownBy(action::run)
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", expectedCode);
    }
}
