package com.petservice.backend.catalog;

import com.petservice.backend.appointment.AppointmentRepository;
import com.petservice.backend.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogService {
    private final GroomingServiceRepository services;
    private final AppointmentRepository appointments;

    public CatalogService(GroomingServiceRepository services, AppointmentRepository appointments) {
        this.services = services;
        this.appointments = appointments;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.Response> list() {
        return services.findByActiveTrueOrderByPopularDescPriceAsc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.Response> listAll() {
        return services.findAllByOrderByActiveDescPopularDescIdAsc().stream().map(this::view).toList();
    }

    @Transactional
    public CatalogDtos.Response create(CatalogDtos.Request r) {
        services.findByNameIgnoreCase(r.name().trim()).ifPresent(existing -> {
            throw new IllegalArgumentException("已存在同名服务项目");
        });
        GroomingService s = new GroomingService();
        apply(s, r);
        return view(services.save(s));
    }

    @Transactional
    public CatalogDtos.Response update(Long id, CatalogDtos.Request r) {
        GroomingService s = services.findById(id)
                .orElseThrow(() -> new NotFoundException("未找到该服务项目"));
        services.findByNameIgnoreCase(r.name().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("已存在同名服务项目");
                });
        apply(s, r);
        return view(s);
    }

    @Transactional
    public void delete(Long id) {
        GroomingService s = services.findById(id)
                .orElseThrow(() -> new NotFoundException("未找到该服务项目"));
        if (appointments.existsByServiceId(id)) {
            throw new IllegalArgumentException("该服务已被预约单关联，建议将其设为停用下架");
        }
        services.delete(s);
    }

    private void apply(GroomingService s, CatalogDtos.Request r) {
        s.setName(r.name().trim());
        s.setDescription(r.description() == null ? null : r.description().trim());
        if (r.category() != null && !r.category().isBlank()) s.setCategory(r.category().trim());
        if (r.color() != null && !r.color().isBlank()) s.setColor(r.color().trim());
        if (r.popular() != null) s.setPopular(r.popular());
        s.setDurationMinutes(r.durationMinutes());
        s.setPrice(r.price());
        if (r.active() != null) s.setActive(r.active());
    }

    private CatalogDtos.Response view(GroomingService s) {
        return new CatalogDtos.Response(
                s.getId(),
                s.getName(),
                s.getDescription(),
                s.getCategory(),
                s.getColor(),
                s.isPopular(),
                s.getDurationMinutes(),
                s.getPrice(),
                s.isActive()
        );
    }
}
