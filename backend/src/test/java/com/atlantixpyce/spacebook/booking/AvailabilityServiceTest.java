package com.atlantixpyce.spacebook.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.atlantixpyce.spacebook.booking.dto.AvailabilityResponse;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.common.OpeningHours;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.ScheduleBlock;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    private static final LocalDate DATE = LocalDate.of(2027, 1, 15);
    private static final Instant NOW = Instant.parse("2027-01-15T07:30:00Z");

    @Mock private ResourceRepository resources;
    @Mock private BookingRepository bookings;
    @Mock private ScheduleBlockRepository blocks;
    @Mock private Resource resource;

    private AvailabilityService service;

    @BeforeEach
    void setUp() {
        OpeningHours hours = new OpeningHours(ZoneId.of("Europe/Madrid"), LocalTime.of(8, 0), LocalTime.of(22, 0));
        service = new AvailabilityService(resources, bookings, blocks, hours, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void marksEachSlotWithItsStatus() {
        when(resource.isActive()).thenReturn(true);
        when(resources.findById(1L)).thenReturn(Optional.of(resource));
        Booking booking = mock(Booking.class);
        when(booking.getStartAt()).thenReturn(Instant.parse("2027-01-15T10:00:00Z"));
        when(booking.getEndAt()).thenReturn(Instant.parse("2027-01-15T11:00:00Z"));
        ScheduleBlock block = mock(ScheduleBlock.class);
        when(block.getStartAt()).thenReturn(Instant.parse("2027-01-15T12:00:00Z"));
        when(block.getEndAt()).thenReturn(Instant.parse("2027-01-15T12:30:00Z"));
        when(bookings.findOverlapping(eq(1L), any(), any(), eq(BookingStatus.ACTIVE))).thenReturn(List.of(booking));
        when(blocks.findOverlapping(eq(1L), any(), any())).thenReturn(List.of(block));

        AvailabilityResponse response = service.forDay(1L, DATE);

        assertThat(response.slots()).hasSize(28); // 14 horas en franjas de 30 minutos
        assertThat(statusAt(response, "07:00")).isEqualTo(SlotStatus.PAST);
        assertThat(statusAt(response, "07:30")).isEqualTo(SlotStatus.FREE);
        assertThat(statusAt(response, "09:30")).isEqualTo(SlotStatus.FREE);
        assertThat(statusAt(response, "10:00")).isEqualTo(SlotStatus.BOOKED);
        assertThat(statusAt(response, "10:30")).isEqualTo(SlotStatus.BOOKED);
        assertThat(statusAt(response, "11:00")).isEqualTo(SlotStatus.FREE);
        assertThat(statusAt(response, "12:00")).isEqualTo(SlotStatus.BLOCKED);
        assertThat(statusAt(response, "12:30")).isEqualTo(SlotStatus.FREE);
    }

    @Test
    void inactiveResourceIsNotFound() {
        when(resource.isActive()).thenReturn(false);
        when(resources.findById(1L)).thenReturn(Optional.of(resource));

        assertThatThrownBy(() -> service.forDay(1L, DATE)).isInstanceOf(NotFoundException.class);
    }

    private static SlotStatus statusAt(AvailabilityResponse response, String utcTime) {
        Instant start = Instant.parse("2027-01-15T" + utcTime + ":00Z");
        return response.slots().stream()
                .filter(slot -> slot.startAt().equals(start))
                .findFirst().orElseThrow().status();
    }
}
