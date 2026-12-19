package com.atlantixpyce.spacebook.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.atlantixpyce.spacebook.booking.dto.OccupancyResponse.ResourceOccupancy;
import com.atlantixpyce.spacebook.common.OpeningHours;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.ScheduleBlock;
import com.atlantixpyce.spacebook.schedule.ScheduleBlockRepository;
import com.atlantixpyce.spacebook.user.User;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class BookingAdminServiceTest {

    private static final LocalDate DAY = LocalDate.of(2027, 1, 15);

    @Mock private BookingRepository bookings;
    @Mock private ScheduleBlockRepository blocks;
    @Mock private ResourceRepository resources;
    @Mock private Resource resource;

    private BookingAdminService service;

    @BeforeEach
    void setUp() {
        service = new BookingAdminService(bookings, blocks, resources,
                new OpeningHours(ZoneId.of("Europe/Madrid"), LocalTime.of(8, 0), LocalTime.of(22, 0)));
        when(resource.getId()).thenReturn(1L);
        when(resources.findAll(any(Sort.class))).thenReturn(List.of(resource));
    }

    @Test
    void occupancyDiscountsOnlyTheBlockedTimeWithinOpeningHours() {
        // Reserva de 3 h y bloqueo de 06:00 a 10:00 en Madrid: solo 2 h caen dentro del horario
        Booking booking = Booking.pending(resource, mock(User.class), at("10:00"), at("13:00"),
                BigDecimal.TEN, at("09:00"), Duration.ofMinutes(15));
        when(bookings.findAllInRange(any(), any(), eq(BookingStatus.ACTIVE))).thenReturn(List.of(booking));
        givenBlock("05:00", "09:00");

        ResourceOccupancy result = service.occupancy(DAY, DAY).resources().get(0);

        assertThat(result.openMinutes()).isEqualTo(14 * 60);
        assertThat(result.blockedMinutes()).isEqualTo(2 * 60);
        assertThat(result.bookedMinutes()).isEqualTo(3 * 60);
        assertThat(result.occupancyPercent()).isEqualByComparingTo("25.0"); // 3 h de 12 h
    }

    @Test
    void fullyBlockedDayHasZeroOccupancy() {
        givenBlock("00:00", "22:30");

        ResourceOccupancy result = service.occupancy(DAY, DAY).resources().get(0);

        assertThat(result.blockedMinutes()).isEqualTo(result.openMinutes());
        assertThat(result.occupancyPercent()).isEqualByComparingTo("0");
    }

    private void givenBlock(String start, String end) {
        ScheduleBlock block = ScheduleBlock.create(resource, at(start), at(end), "Maintenance", mock(User.class));
        when(blocks.findAllInRange(any(), any())).thenReturn(List.of(block));
    }

    private static Instant at(String utcTime) {
        return Instant.parse("2027-01-15T" + utcTime + ":00Z");
    }
}
