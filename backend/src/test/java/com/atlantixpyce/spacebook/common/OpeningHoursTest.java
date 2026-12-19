package com.atlantixpyce.spacebook.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OpeningHoursTest {

    private final OpeningHours hours =
            new OpeningHours(ZoneId.of("Europe/Madrid"), LocalTime.of(8, 0), LocalTime.of(22, 0));

    @ParameterizedTest(name = "{0} -> {1} within opening hours: {2}")
    @CsvSource({
        "2027-01-15T07:00:00Z, 2027-01-15T08:00:00Z, true",  // 08:00-09:00 en Madrid
        "2027-01-15T20:00:00Z, 2027-01-15T21:00:00Z, true",  // 21:00-22:00
        "2027-01-15T06:30:00Z, 2027-01-15T07:30:00Z, false", // 07:30-08:30
        "2027-01-15T20:30:00Z, 2027-01-15T21:30:00Z, false", // 21:30-22:30
        "2027-01-15T20:00:00Z, 2027-01-16T08:00:00Z, false", // cruza la medianoche
        "2027-07-15T06:00:00Z, 2027-07-15T07:00:00Z, true"   // 08:00-09:00 en horario de verano
    })
    void checksLocalOpeningHours(Instant start, Instant end, boolean expected) {
        assertThat(hours.contains(start, end)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "on {0} it opens at {1}")
    @CsvSource({
        "2027-01-15, 2027-01-15T07:00:00Z", // invierno: UTC+1
        "2027-07-15, 2027-07-15T06:00:00Z"  // verano: UTC+2
    })
    void opensAtEightLocalTimeAllYearRound(LocalDate date, Instant expected) {
        assertThat(hours.opening(date)).isEqualTo(expected);
    }
}
