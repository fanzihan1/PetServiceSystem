package com.petservice.backend.pet;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PetRepository extends JpaRepository<Pet, Long> {
    List<Pet> findByOwnerIdOrderByCreatedAtAscIdAsc(Long ownerId);
    List<Pet> findByOwnerIdOrderByName(Long ownerId);

    @EntityGraph(attributePaths = {"owner"})
    List<Pet> findAllByOrderByIdAsc();
}
