package com.atlantixpyce.spacebook.booking;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
        select count(b) > 0 from Booking b
        where b.resource.id = :resourceId
          and b.status in :statuses
          and b.startAt < :end and b.endAt > :start
        """)
    boolean existsOverlapping(Long resourceId, Instant start, Instant end, Collection<BookingStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(Long id);

    @Query("""
        select b from Booking b join fetch b.resource
        where b.user.id = :userId
        order by b.startAt desc
        """)
    List<Booking> findAllByUserWithResource(Long userId);

    @Query("""
        select b from Booking b
        where b.resource.id = :resourceId
        and b.status in :statuses
        and b.startAt < :to and b.endAt > :from
        """)
    List<Booking> findOverlapping(Long resourceId, Instant from, Instant to, Collection<BookingStatus> statuses);

    @Query("""
        select b from Booking b join fetch b.resource join fetch b.user
        where b.status in :statuses
        and b.startAt < :to and b.endAt > :from
        order by b.startAt, b.id
        """)
    List<Booking> findAllInRange(Instant from, Instant to, Collection<BookingStatus> statuses);

}