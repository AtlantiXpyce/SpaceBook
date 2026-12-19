package com.atlantixpyce.spacebook.resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.resource.dto.AdminResourceResponse;
import com.atlantixpyce.spacebook.resource.dto.CreateResourceRequest;
import com.atlantixpyce.spacebook.resource.dto.UpdateResourceRequest;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ResourceAdminServiceTest {

    @Mock private ResourceRepository resources;
    @InjectMocks private ResourceAdminService service;

    @Test
    void createsActiveResource() {
        when(resources.save(any(Resource.class))).thenAnswer(call -> call.getArgument(0));

        AdminResourceResponse created = service.create(
                new CreateResourceRequest(" Sala Nueva ", ResourceType.ROOM, 6, new BigDecimal("20.00")));

        assertThat(created.name()).isEqualTo("Sala Nueva");
        assertThat(created.active()).isTrue();
    }

    @Test
    void updatesRateAndDeactivatesWithTheCurrentVersion() {
        Resource resource = existingResource();

        AdminResourceResponse updated = service.update(1L, update(3L));

        assertThat(updated.hourlyRate()).isEqualByComparingTo("30.00");
        assertThat(resource.isActive()).isFalse();
    }

    @Test
    void rejectsAnUpdateBasedOnAnOldVersion() {
        Resource resource = existingResource();

        assertThatThrownBy(() -> service.update(1L, update(2L)))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "STALE_RESOURCE");
        assertThat(resource.getHourlyRate()).isEqualByComparingTo("20.00");
    }

    @Test
    void updatingAnUnknownResourceIsNotFound() {
        when(resources.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, update(0L))).isInstanceOf(NotFoundException.class);
    }

    private Resource existingResource() {
        Resource resource = Resource.create("Sala", ResourceType.ROOM, 6, new BigDecimal("20.00"));
        ReflectionTestUtils.setField(resource, "version", 3L);
        when(resources.findByIdForUpdate(1L)).thenReturn(Optional.of(resource));
        return resource;
    }

    private static UpdateResourceRequest update(Long version) {
        return new UpdateResourceRequest("Sala", ResourceType.ROOM, 6, new BigDecimal("30.00"), false, version);
    }
}
