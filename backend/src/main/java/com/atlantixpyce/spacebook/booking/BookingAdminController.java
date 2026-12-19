package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.booking.dto.AdminBookingResponse;
import com.atlantixpyce.spacebook.booking.dto.OccupancyResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class BookingAdminController {

    private final BookingAdminService service;

    public BookingAdminController(BookingAdminService service) {
        this.service = service;
    }

    @GetMapping("/bookings")
    public List<AdminBookingResponse> bookings(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findInRange(from, to);
    }

    @GetMapping("/occupancy")
    public OccupancyResponse occupancy(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.occupancy(from, to);
    }
}
