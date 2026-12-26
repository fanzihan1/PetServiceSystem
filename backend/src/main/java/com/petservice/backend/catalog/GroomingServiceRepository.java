package com.petservice.backend.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GroomingServiceRepository extends JpaRepository<GroomingService, Long> {
    List<GroomingService> findByActiveTrueOrderByPopularDescPriceAsc();
    List<GroomingService> findByActiveTrueOrderByName();
    List<GroomingService> findAllByOrderByActiveDescPopularDescIdAsc();
    Optional<GroomingService> findByNameIgnoreCase(String name);
}
