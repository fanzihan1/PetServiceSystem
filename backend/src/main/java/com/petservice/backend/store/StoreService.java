package com.petservice.backend.store;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class StoreService {
    private final StoreRepository stores;

    public StoreService(StoreRepository stores) {
        this.stores = stores;
    }

    public List<StoreDtos.Response> list() {
        return stores.findAllByOrderByName().stream()
                .map(store -> new StoreDtos.Response(
                        store.getId(), store.getName(), store.getAddress(), store.getPhone(),
                        store.getDistance(), store.getRating(), store.getSlots()
                ))
                .toList();
    }
}
