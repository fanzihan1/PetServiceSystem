package com.petservice.backend.pet;
import jakarta.validation.constraints.*;
public final class PetDtos {
    private PetDtos() {}
    public record Request(@NotBlank @Size(max=80) String name, @NotBlank @Size(max=40) String species,
                          @Size(max=80) String breed, @Min(0) @Max(50) Integer ageYears,
                          @Size(max=30) String weight, @Size(max=500) String notes) {}
    public record Response(Long id, String name, String species, String breed, Integer ageYears,
                           String weight, String notes) {}
}
