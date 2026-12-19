package com.atlantixpyce.spacebook.schedule;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ScheduleBlockRepository extends JpaRepository<ScheduleBlock, Long> {

    @Query("""
        select count(s) > 0 from ScheduleBlock s
        where s.resource.id = :resourceId
          and s.startAt < :end and s.endAt > :start
        """)
    boolean existsOverlapping(Long resourceId, Instant start, Instant end);

    @Query("""
        select s from ScheduleBlock s
        where s.resource.id = :resourceId
        and s.startAt < :to and s.endAt > :from
        """)
    List<ScheduleBlock> findOverlapping(Long resourceId, Instant from, Instant to);

    @Query("""
        select s from ScheduleBlock s join fetch s.resource
        where s.startAt < :to and s.endAt > :from
        order by s.startAt, s.id
        """)
    List<ScheduleBlock> findAllInRange(Instant from, Instant to);
}