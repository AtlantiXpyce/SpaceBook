package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.booking.dto.BookingResponse;
import com.atlantixpyce.spacebook.booking.dto.CreateBookingRequest;
import com.atlantixpyce.spacebook.security.AppUserPrincipal;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@AuthenticationPrincipal AppUserPrincipal user,
                                                  @Valid @RequestBody CreateBookingRequest request) {
        BookingResponse created = bookingService.create(user.id(), request);
        return ResponseEntity.created(URI.create("/api/bookings/" + created.id())).body(created);
    }
    
}