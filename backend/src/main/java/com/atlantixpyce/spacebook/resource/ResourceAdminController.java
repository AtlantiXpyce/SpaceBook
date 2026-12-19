package com.atlantixpyce.spacebook.resource;

import com.atlantixpyce.spacebook.resource.dto.AdminResourceResponse;
import com.atlantixpyce.spacebook.resource.dto.CreateResourceRequest;
import com.atlantixpyce.spacebook.resource.dto.UpdateResourceRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/resources")
@PreAuthorize("hasRole('ADMIN')")
public class ResourceAdminController {

    private final ResourceAdminService service;

    public ResourceAdminController(ResourceAdminService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminResourceResponse> list() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminResourceResponse create(@Valid @RequestBody CreateResourceRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public AdminResourceResponse update(@PathVariable Long id, @Valid @RequestBody UpdateResourceRequest request) {
        return service.update(id, request);
    }
}
