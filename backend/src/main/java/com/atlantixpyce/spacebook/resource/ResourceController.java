package com.atlantixpyce.spacebook.resource;

import com.atlantixpyce.spacebook.booking.AvailabilityService;
import com.atlantixpyce.spacebook.booking.dto.AvailabilityResponse;
import com.atlantixpyce.spacebook.resource.dto.ResourceResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceRepository resources;
    private final AvailabilityService availability;

    public ResourceController(ResourceRepository resources, AvailabilityService availability) {
        this.resources = resources;
        this.availability = availability;
    }

    @GetMapping
    public List<ResourceResponse> list() {
        return resources.findByActiveTrueOrderByNameAsc().stream()
                .map(ResourceResponse::from)
                .toList();
    }

    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(@PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return availability.forDay(id, date);
    }
}