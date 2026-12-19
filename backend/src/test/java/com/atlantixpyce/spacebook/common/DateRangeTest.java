package com.atlantixpyce.spacebook.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class DateRangeTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final LocalDate DAY = LocalDate.of(2027, 1, 15);

    @Test
    void includesBothDaysInLocalTime() {
        DateRange range = DateRange.of(DAY, DAY, MADRID);

        assertThat(range.start()).isEqualTo(Instant.parse("2027-01-14T23:00:00Z"));
        assertThat(range.end()).isEqualTo(Instant.parse("2027-01-15T23:00:00Z"));
    }

    @Test
    void allowsThirtyOneDaysAtMost() {
        assertThat(DateRange.of(DAY, DAY.plusDays(30), MADRID).to()).isEqualTo(DAY.plusDays(30));
        assertRejected(DAY.plusDays(31), "RANGE_TOO_LARGE");
    }

    @Test
    void rejectsReversedRange() {
        assertRejected(DAY.minusDays(1), "INVALID_RANGE");
    }

    private static void assertRejected(LocalDate to, String expectedCode) {
        assertThatThrownBy(() -> DateRange.of(DAY, to, MADRID))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", expectedCode);
    }
}
