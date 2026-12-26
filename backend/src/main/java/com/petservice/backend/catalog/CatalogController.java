package com.petservice.backend.catalog;

import com.petservice.backend.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/services")
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<CatalogDtos.Response>> list() {
        return ApiResponse.ok(service.list());
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<CatalogDtos.Response>> listAll() {
        return ApiResponse.ok(service.listAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CatalogDtos.Response> create(@Valid @RequestBody CatalogDtos.Request r) {
        return ApiResponse.ok(service.create(r));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CatalogDtos.Response> update(@PathVariable Long id, @Valid @RequestBody CatalogDtos.Request r) {
        return ApiResponse.ok(service.update(id, r));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null, "服务项目已删除");
    }
}
