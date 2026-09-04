package com.petservice.backend.store;

import com.petservice.backend.common.ApiResponse;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/stores")
public class StoreController {
    private final StoreService service;

    public StoreController(StoreService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<StoreDtos.Response>> list() {
        return ApiResponse.ok(service.list());
    }
}
