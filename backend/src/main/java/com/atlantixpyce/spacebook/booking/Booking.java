package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "bookings")
public class Booking {

    private static final Duration USER_CANCEL_NOTICE = Duration.ofHours(2);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_id")
    private Resource resource;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "reminder_sent", nullable = false)
    private boolean reminderSent;

    @Column(name = "cancel_reason")
    private String cancelReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Booking() {}

    public static Booking pending(Resource resource, User user, Instant start, Instant end,
                                  BigDecimal price, Instant now, Duration holdFor) {
        Booking b = new Booking();
        b.resource = resource;
        b.user = user;
        b.startAt = start;
        b.endAt = end;
        b.totalPrice = price;
        b.status = BookingStatus.PENDING;
        b.expiresAt = now.plus(holdFor);
        b.createdAt = now;
        b.updatedAt = now;
        return b;
    }

    public void confirm(Instant now) {
        if (status != BookingStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "Only pending bookings can be confirmed");
        }
        if (!now.isBefore(expiresAt)) {
            throw new ConflictException("BOOKING_EXPIRED", "The booking hold has expired");
        }
        status = BookingStatus.CONFIRMED;
        expiresAt = null;
        updatedAt = now;
    }

    public void cancel(String reason, Instant now, boolean byAdmin) {
        if (!BookingStatus.ACTIVE.contains(status)) {
            throw new ConflictException("INVALID_STATE", "Booking is already " + status);
        }
        if (status == BookingStatus.CONFIRMED && !byAdmin
                && now.isAfter(startAt.minus(USER_CANCEL_NOTICE))) {
            throw new ConflictException("CANCELLATION_TOO_LATE",
                    "Confirmed bookings can only be cancelled up to 2 hours before start");
        }
        status = BookingStatus.CANCELLED;
        cancelReason = reason;
        updatedAt = now;
    }

    public boolean isOwnedBy(Long userId) { return user.getId().equals(userId); }

    public Long getId() { return id; }
    public Resource getResource() { return resource; }
    public User getUser() { return user; }
    public Instant getStartAt() { return startAt; }
    public Instant getEndAt() { return endAt; }
    public BookingStatus getStatus() { return status; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getCancelReason() { return cancelReason; }
    
}