package com.atlantixpyce.spacebook.booking;

import java.util.EnumSet;
import java.util.Set;

public enum BookingStatus {
    PENDING, CONFIRMED, CANCELLED, EXPIRED;

    /** Estados que ocupan hueco: los mismos que filtra la restricción EXCLUDE. */
    public static final Set<BookingStatus> ACTIVE = EnumSet.of(PENDING, CONFIRMED);
}