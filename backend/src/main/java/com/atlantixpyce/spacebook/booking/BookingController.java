package com.atlantixpyce.spacebook.booking;

import com.atlantixpyce.spacebook.booking.dto.BookingResponse;
import com.atlantixpyce.spacebook.booking.dto.CancelBookingRequest;
import com.atlantixpyce.spacebook.booking.dto.CreateBookingRequest;
import com.atlantixpyce.spacebook.security.AppUserPrincipal;

import jakarta.validation.Valid;

import java.net.URI;
import java.util.List;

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

    @GetMapping("/me")
    public List<BookingResponse> mine(@AuthenticationPrincipal AppUserPrincipal user) {
        return bookingService.findMine(user.id());
    }

    @PostMapping("/{id}/confirm")
    public BookingResponse confirm(@PathVariable Long id,
                                @AuthenticationPrincipal AppUserPrincipal user) {
        return bookingService.confirm(id, user);
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id,
                                @AuthenticationPrincipal AppUserPrincipal user,
                                @Valid @RequestBody(required = false) CancelBookingRequest body) {
        return bookingService.cancel(id, user, body == null ? null : body.reason());
    }

}