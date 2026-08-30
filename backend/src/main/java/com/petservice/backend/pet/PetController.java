package com.petservice.backend.pet;

import com.petservice.backend.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/pets")
public class PetController {
    private final PetService service; public PetController(PetService service) { this.service=service; }
    @GetMapping public ApiResponse<List<PetDtos.Response>> list() { return ApiResponse.ok(service.list()); }
    @PostMapping public ApiResponse<PetDtos.Response> create(@Valid @RequestBody PetDtos.Request request) { return ApiResponse.ok(service.create(request)); }
    @PutMapping("/{id}") public ApiResponse<PetDtos.Response> update(@PathVariable Long id, @Valid @RequestBody PetDtos.Request request) { return ApiResponse.ok(service.update(id,request)); }
    @DeleteMapping("/{id}") public ApiResponse<Void> delete(@PathVariable Long id) { service.delete(id); return ApiResponse.ok(null, "Pet deleted"); }
}
