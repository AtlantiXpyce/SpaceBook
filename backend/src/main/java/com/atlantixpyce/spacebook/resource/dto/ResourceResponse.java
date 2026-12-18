package com.atlantixpyce.spacebook.resource.dto;

import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceType;
import java.math.BigDecimal;

public record ResourceResponse(Long id, String name, ResourceType type,
                               int capacity, BigDecimal hourlyRate) {
    public static ResourceResponse from(Resource r) {
        return new ResourceResponse(r.getId(), r.getName(), r.getType(),
                r.getCapacity(), r.getHourlyRate());
    }
}