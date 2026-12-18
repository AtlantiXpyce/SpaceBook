package com.atlantixpyce.spacebook.booking;

import java.time.Instant;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
        select count(b) > 0 from Booking b
        where b.resource.id = :resourceId
          and b.status in :statuses
          and b.startAt < :end and b.endAt > :start
        """)
    boolean existsOverlapping(Long resourceId, Instant start, Instant end, Collection<BookingStatus> statuses);

}