package com.atlantixpyce.spacebook.common;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Rango de días locales, ambos incluidos, convertido a instantes UTC [start, end). */
public record DateRange(LocalDate from, LocalDate to, Instant start, Instant end) {

    private static final int MAX_DAYS = 31;

    public static DateRange of(LocalDate from, LocalDate to, ZoneId zone) {
        if (to.isBefore(from)) {
            throw new BusinessRuleException("INVALID_RANGE", "'from' must not be after 'to'");
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new BusinessRuleException("RANGE_TOO_LARGE", "The range cannot exceed " + MAX_DAYS + " days");
        }
        return new DateRange(from, to, from.atStartOfDay(zone).toInstant(),
                to.plusDays(1).atStartOfDay(zone).toInstant());
    }
}
