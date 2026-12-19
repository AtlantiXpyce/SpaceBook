package com.atlantixpyce.spacebook.resource;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "resources")
public class Resource {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ResourceType type;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(nullable = false)
    private boolean active;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected Resource() {}

    public static Resource create(String name, ResourceType type, int capacity, BigDecimal hourlyRate) {
        Resource r = new Resource();
        r.update(name, type, capacity, hourlyRate, true);
        return r;
    }

    public void update(String name, ResourceType type, int capacity, BigDecimal hourlyRate, boolean active) {
        this.name = name;
        this.type = type;
        this.capacity = capacity;
        this.hourlyRate = hourlyRate;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public ResourceType getType() { return type; }
    public int getCapacity() { return capacity; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public boolean isActive() { return active; }
    public Long getVersion() { return version; }

}