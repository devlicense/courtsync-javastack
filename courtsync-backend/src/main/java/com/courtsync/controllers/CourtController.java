package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.models.Court;
import com.courtsync.services.CourtService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/courts")
public class CourtController {

    private final CourtService courtService;

    public CourtController(CourtService courtService) {
        this.courtService = courtService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ApiResponse<Map<String, Object>> create(@RequestBody Court court) {
        return ApiResponse.ok(Map.of("court", courtService.create(court)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ApiResponse<Map<String, Object>> update(@PathVariable String id, @RequestBody Court court) {
        return ApiResponse.ok(Map.of("court", courtService.update(id, court)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ApiResponse<Object> delete(@PathVariable String id) {
        courtService.softDelete(id);
        return ApiResponse.message("Court deactivated");
    }
}
