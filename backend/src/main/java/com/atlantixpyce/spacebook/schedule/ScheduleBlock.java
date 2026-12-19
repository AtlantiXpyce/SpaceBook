package com.atlantixpyce.spacebook.schedule;

import java.time.Instant;

import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "schedule_blocks")
public class ScheduleBlock {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_id")
    private Resource resource;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(nullable = false)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected ScheduleBlock() {}

    public static ScheduleBlock create(Resource resource, Instant start, Instant end, String reason, User createdBy) {
        ScheduleBlock b = new ScheduleBlock();
        b.resource = resource;
        b.startAt = start;
        b.endAt = end;
        b.reason = reason;
        b.createdBy = createdBy;
        return b;
    }

    public Long getId() { return id; }
    public Resource getResource() { return resource; }
    public Instant getStartAt() { return startAt; }
    public Instant getEndAt() { return endAt; }
    public String getReason() { return reason; }

}