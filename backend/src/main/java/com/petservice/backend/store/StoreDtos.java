package com.petservice.backend.store;

import java.math.BigDecimal;

public final class StoreDtos {
    private StoreDtos() {}

    public record Response(Long id, String name, String address, String phone,
                           String distance, BigDecimal rating, String slots) {}
}
