package com.atlantixpyce.spacebook.booking;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlantixpyce.spacebook.common.BusinessRuleException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BookingRulesTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");

    private final BookingRules rules = new BookingRules();

    @ParameterizedTest(name = "{0} -> {1} is rejected with {2}")
    @CsvSource({
        "2027-01-15T11:00:00Z, 2027-01-15T10:00:00Z, INVALID_RANGE",
        "2027-01-15T10:00:00Z, 2027-01-15T10:00:00Z, INVALID_RANGE",
        "2027-01-15T10:00:00Z, 2027-01-15T10:15:00Z, INVALID_DURATION",
        "2027-01-15T08:00:00Z, 2027-01-15T16:30:00Z, INVALID_DURATION",
        "2027-01-15T10:15:00Z, 2027-01-15T11:15:00Z, NOT_ALIGNED",
        "2027-01-15T10:00:01Z, 2027-01-15T11:00:01Z, NOT_ALIGNED",
        "2027-01-10T08:30:00Z, 2027-01-10T09:30:00Z, IN_THE_PAST",
        "2027-03-11T09:30:00Z, 2027-03-11T10:30:00Z, TOO_FAR_AHEAD"
    })
    void rejectsInvalidBookings(Instant start, Instant end, String expectedCode) {
        assertThatThrownBy(() -> rules.validateNewBooking(start, end, NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", expectedCode);
    }

    @ParameterizedTest(name = "{0} minutes is allowed")
    @CsvSource({"30", "480"})
    void acceptsMinimumAndMaximumDuration(long minutes) {
        Instant start = Instant.parse("2027-01-15T10:00:00Z");

        assertThatCode(() -> rules.validateNewBooking(start, start.plus(Duration.ofMinutes(minutes)), NOW))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsBookingStartingNowAndExactlySixtyDaysAhead() {
        Instant limit = NOW.plus(Duration.ofDays(60));

        assertThatCode(() -> {
            rules.validateNewBooking(NOW, NOW.plus(Duration.ofHours(1)), NOW);
            rules.validateNewBooking(limit, limit.plus(Duration.ofHours(1)), NOW);
        }).doesNotThrowAnyException();
    }
}
