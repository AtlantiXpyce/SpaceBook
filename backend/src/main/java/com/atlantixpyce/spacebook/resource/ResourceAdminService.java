package com.atlantixpyce.spacebook.resource;

import com.atlantixpyce.spacebook.common.ConflictException;
import com.atlantixpyce.spacebook.common.NotFoundException;
import com.atlantixpyce.spacebook.resource.dto.AdminResourceResponse;
import com.atlantixpyce.spacebook.resource.dto.CreateResourceRequest;
import com.atlantixpyce.spacebook.resource.dto.UpdateResourceRequest;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceAdminService {

    private final ResourceRepository resources;

    public ResourceAdminService(ResourceRepository resources) {
        this.resources = resources;
    }

    @Transactional(readOnly = true)
    public List<AdminResourceResponse> findAll() {
        return resources.findAll(Sort.by("name")).stream().map(AdminResourceResponse::from).toList();
    }

    @Transactional
    public AdminResourceResponse create(CreateResourceRequest req) {
        Resource resource = resources.save(
                Resource.create(req.name().trim(), req.type(), req.capacity(), req.hourlyRate()));
        return AdminResourceResponse.from(resource);
    }

    @Transactional
    public AdminResourceResponse update(Long id, UpdateResourceRequest req) {
        // Mismo bloqueo que al reservar: la tarifa no puede cambiar a mitad de una reserva
        Resource resource = resources.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Resource " + id + " not found"));
        if (!resource.getVersion().equals(req.version())) {
            throw new ConflictException("STALE_RESOURCE", "The resource was modified by someone else; reload it");
        }
        resource.update(req.name().trim(), req.type(), req.capacity(), req.hourlyRate(), req.active());
        resources.flush(); // incrementa la versión antes de devolverla
        return AdminResourceResponse.from(resource);
    }
}
