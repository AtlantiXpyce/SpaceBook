package com.atlantixpyce.spacebook.common;

import java.time.*;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("spacebook.opening-hours")
public record OpeningHours(ZoneId zone, LocalTime opensAt, LocalTime closesAt) {

    public boolean contains(Instant start, Instant end) {
        ZonedDateTime s = start.atZone(zone);
        ZonedDateTime e = end.atZone(zone);
        return s.toLocalDate().equals(e.toLocalDate())
                && !s.toLocalTime().isBefore(opensAt)
                && !e.toLocalTime().isAfter(closesAt);
    }

    public Instant opening(LocalDate date) { return date.atTime(opensAt).atZone(zone).toInstant(); }
    public Instant closing(LocalDate date) { return date.atTime(closesAt).atZone(zone).toInstant(); }
}