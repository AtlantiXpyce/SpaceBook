package com.atlantixpyce.spacebook.schedule;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ScheduleBlockRepository extends JpaRepository<ScheduleBlock, Long> {

    @Query("""
        select count(s) > 0 from ScheduleBlock s
        where s.resource.id = :resourceId
          and s.startAt < :end and s.endAt > :start
        """)
    boolean existsOverlapping(Long resourceId, Instant start, Instant end);
    
}