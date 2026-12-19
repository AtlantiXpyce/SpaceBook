package com.atlantixpyce.spacebook.resource.dto;

import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceType;
import java.math.BigDecimal;

public record AdminResourceResponse(Long id, String name, ResourceType type, int capacity,
                                    BigDecimal hourlyRate, boolean active, Long version) {
    public static AdminResourceResponse from(Resource r) {
        return new AdminResourceResponse(r.getId(), r.getName(), r.getType(), r.getCapacity(),
                r.getHourlyRate(), r.isActive(), r.getVersion());
    }
}
