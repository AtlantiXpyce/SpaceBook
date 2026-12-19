package com.atlantixpyce.spacebook.schedule;

import com.atlantixpyce.spacebook.schedule.dto.CreateScheduleBlockRequest;
import com.atlantixpyce.spacebook.schedule.dto.ScheduleBlockResponse;
import com.atlantixpyce.spacebook.security.AppUserPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/schedule-blocks")
@PreAuthorize("hasRole('ADMIN')")
public class ScheduleBlockController {

    private final ScheduleBlockService service;

    public ScheduleBlockController(ScheduleBlockService service) {
        this.service = service;
    }

    @GetMapping
    public List<ScheduleBlockResponse> list(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findInRange(from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleBlockResponse create(@AuthenticationPrincipal AppUserPrincipal admin,
                                        @Valid @RequestBody CreateScheduleBlockRequest request) {
        return service.create(admin.id(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
