package com.petservice.backend.store;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StoreRepository extends JpaRepository<Store, Long> {
    List<Store> findByActiveTrueOrderByIdAsc();
    List<Store> findAllByOrderByActiveDescIdAsc();
    List<Store> findAllByOrderByName();
    Optional<Store> findByNameIgnoreCase(String name);
}
