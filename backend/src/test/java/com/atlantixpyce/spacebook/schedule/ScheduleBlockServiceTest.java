package com.atlantixpyce.spacebook.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.atlantixpyce.spacebook.booking.BookingRepository;
import com.atlantixpyce.spacebook.booking.BookingStatus;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.common.OpeningHours;
import com.atlantixpyce.spacebook.resource.Resource;
import com.atlantixpyce.spacebook.resource.ResourceRepository;
import com.atlantixpyce.spacebook.schedule.dto.CreateScheduleBlockRequest;
import com.atlantixpyce.spacebook.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScheduleBlockServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");
    private static final Instant START = Instant.parse("2027-01-15T10:00:00Z");
    private static final Instant END = Instant.parse("2027-01-15T12:00:00Z");

    @Mock private ScheduleBlockRepository blocks;
    @Mock private BookingRepository bookings;
    @Mock private ResourceRepository resources;
    @Mock private UserRepository users;
    @Mock private Resource resource;

    private ScheduleBlockService service;

    @BeforeEach
    void setUp() {
        service = new ScheduleBlockService(blocks, bookings, resources, users,
                new OpeningHours(ZoneId.of("Europe/Madrid"), LocalTime.of(8, 0), LocalTime.of(22, 0)),
                Clock.fixed(NOW, ZoneOffset.UTC));
        lenient().when(resource.getId()).thenReturn(1L);
        lenient().when(resources.findByIdForUpdate(1L)).thenReturn(Optional.of(resource));
    }

    @Test
    void locksTheResourceBeforeCheckingAndSaving() {
        when(blocks.save(any())).thenAnswer(call -> call.getArgument(0));

        assertThat(service.create(9L, request(START, END)).reason()).isEqualTo("Maintenance");

        InOrder order = inOrder(resources, bookings, blocks);
        order.verify(resources).findByIdForUpdate(1L);
        order.verify(bookings).existsOverlapping(1L, START, END, BookingStatus.ACTIVE);
        order.verify(blocks).save(any());
    }

    @Test
    void rejectsBlockOverActiveBookings() {
        when(bookings.existsOverlapping(1L, START, END, BookingStatus.ACTIVE)).thenReturn(true);

        assertRejected(request(START, END), "BLOCK_OVERLAPS_BOOKINGS");
    }

    @Test
    void rejectsBlockOverAnotherBlock() {
        when(blocks.existsOverlapping(1L, START, END)).thenReturn(true);

        assertRejected(request(START, END), "BLOCK_OVERLAPS_BLOCK");
    }

    @Test
    void rejectsInvalidOrPastRanges() {
        assertRejected(request(END, START), "INVALID_RANGE");
        assertRejected(request(NOW.minusSeconds(3600), NOW), "IN_THE_PAST");
    }

    @Test
    void deletingAnUnknownBlockIsNotFound() {
        when(blocks.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(NotFoundException.class);
    }

    private void assertRejected(CreateScheduleBlockRequest request, String expectedCode) {
        assertThatThrownBy(() -> service.create(9L, request)).hasFieldOrPropertyWithValue("code", expectedCode);
        verify(blocks, never()).save(any());
    }

    private static CreateScheduleBlockRequest request(Instant start, Instant end) {
        return new CreateScheduleBlockRequest(1L, start, end, "Maintenance");
    }
}
