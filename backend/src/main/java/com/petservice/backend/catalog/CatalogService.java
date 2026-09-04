package com.petservice.backend.catalog;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CatalogService {
    private final GroomingServiceRepository services;
    public CatalogService(GroomingServiceRepository services) { this.services=services; }
    public List<CatalogDtos.Response> list() { return services.findByActiveTrueOrderByName().stream().map(this::view).toList(); }
    public List<CatalogDtos.Response> listAll() { return services.findAll().stream().map(this::view).toList(); }
    @Transactional public CatalogDtos.Response create(CatalogDtos.Request r) { GroomingService s=new GroomingService(); apply(s,r); return view(services.save(s)); }
    @Transactional public CatalogDtos.Response update(Long id, CatalogDtos.Request r) { GroomingService s=services.findById(id).orElseThrow(() -> new IllegalArgumentException("Service not found")); apply(s,r); return view(s); }
    private void apply(GroomingService s, CatalogDtos.Request r) {
        s.setName(r.name().trim());
        s.setDescription(r.description());
        if (r.category() != null && !r.category().isBlank()) s.setCategory(r.category().trim());
        if (r.color() != null && !r.color().isBlank()) s.setColor(r.color().trim());
        if (r.popular() != null) s.setPopular(r.popular());
        s.setDurationMinutes(r.durationMinutes());
        s.setPrice(r.price());
        if (r.active()!=null) s.setActive(r.active());
    }
    private CatalogDtos.Response view(GroomingService s) {
        return new CatalogDtos.Response(s.getId(),s.getName(),s.getDescription(),s.getCategory(),
                s.getColor(),s.isPopular(),s.getDurationMinutes(),s.getPrice(),s.isActive());
    }
}
