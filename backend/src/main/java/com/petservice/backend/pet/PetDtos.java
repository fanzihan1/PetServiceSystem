package com.petservice.backend.pet;
import jakarta.validation.constraints.*;
public final class PetDtos {
    private PetDtos() {}
    public record Request(@NotBlank String name, @NotBlank String species, String breed,
                          @Min(0) Integer ageYears, @Size(max=500) String notes) {}
    public record Response(Long id, String name, String species, String breed, Integer ageYears, String notes) {}
}
