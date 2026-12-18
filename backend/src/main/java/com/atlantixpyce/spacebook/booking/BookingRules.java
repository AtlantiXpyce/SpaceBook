package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.common.BusinessRuleException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class BookingRules {
    static final Duration SLOT = Duration.ofMinutes(30);
    static final Duration MIN_DURATION = Duration.ofMinutes(30);
    static final Duration MAX_DURATION = Duration.ofHours(8);
    static final Duration MAX_ADVANCE = Duration.ofDays(60);

    public void validateNewBooking(Instant start, Instant end, Instant now) {
        if (!start.isBefore(end)) {
            throw new BusinessRuleException("INVALID_RANGE", "startAt must be before endAt");
        }
        Duration d = Duration.between(start, end);
        if (d.compareTo(MIN_DURATION) < 0 || d.compareTo(MAX_DURATION) > 0) {
            throw new BusinessRuleException("INVALID_DURATION", "Duration must be between 30 minutes and 8 hours");
        }
        if (!isAligned(start) || !isAligned(end)) {
            throw new BusinessRuleException("NOT_ALIGNED", "Times must be multiples of 30 minutes");
        }
        if (start.isBefore(now)) {
            throw new BusinessRuleException("IN_THE_PAST", "Cannot book in the past");
        }
        if (start.isAfter(now.plus(MAX_ADVANCE))) {
            throw new BusinessRuleException("TOO_FAR_AHEAD", "Cannot book more than 60 days ahead");
        }
    }

    private boolean isAligned(Instant t) {
        return t.getNano() == 0 && t.getEpochSecond() % SLOT.toSeconds() == 0;
    }
}