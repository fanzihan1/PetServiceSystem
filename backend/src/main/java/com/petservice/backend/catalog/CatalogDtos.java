package com.petservice.backend.catalog;
import jakarta.validation.constraints.*; import java.math.BigDecimal;
public final class CatalogDtos {
    private CatalogDtos() {}
    public record Request(@NotBlank String name, String description, String category, String color,
                          Boolean popular, @Positive Integer durationMinutes,
                          @PositiveOrZero BigDecimal price, Boolean active) {}
    public record Response(Long id, String name, String description, String category, String color,
                           boolean popular, Integer durationMinutes, BigDecimal price, boolean active) {}
}
