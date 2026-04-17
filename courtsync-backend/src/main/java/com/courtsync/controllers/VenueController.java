package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.models.Court;
import com.courtsync.models.Venue;
import com.courtsync.security.RoleGuard;
import com.courtsync.services.VenueService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/venues")
public class VenueController {

    private final VenueService venueService;
    private final RoleGuard roleGuard;

    public VenueController(VenueService venueService, RoleGuard roleGuard) {
        this.venueService = venueService;
        this.roleGuard = roleGuard;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(@RequestParam(required = false) String city,
                                                 @RequestParam(required = false) Double minPrice,
                                                 @RequestParam(required = false) Double maxPrice,
                                                 @RequestParam(required = false) String amenities,
                                                 @RequestParam(required = false) String search,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int limit,
                                                 @RequestParam(defaultValue = "-createdAt") String sort) {
        return ApiResponse.ok(venueService.list(city, minPrice, maxPrice, amenities, search, page, limit, sort));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> get(@PathVariable String id) {
        return ApiResponse.ok(venueService.get(id));
    }

    // BUG: BE-02 — these mutating endpoints are missing role guards.
    // Any authenticated user (including players) can create/update/delete venues.
    // Should be: @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @PostMapping
    public ApiResponse<Map<String, Object>> create(@RequestBody Venue venue) {
        Venue saved = venueService.create(venue, roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("venue", saved));
    }

    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable String id, @RequestBody Map<String, Object> updates) {
        return ApiResponse.ok(Map.of("venue", venueService.update(id, updates)));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Object> delete(@PathVariable String id) {
        venueService.softDelete(id);
        return ApiResponse.message("Venue deactivated");
    }

    @PostMapping("/{id}/photos")
    public ApiResponse<Map<String, Object>> uploadPhotos(@PathVariable String id) {
        // Multipart handling left minimal for brevity — the flow works
        // via a signed URL in production. Return whatever the venue has today.
        return ApiResponse.ok(Map.of("photos", List.of()));
    }

    // ----- Nested court routes -----

    @GetMapping("/{id}/courts")
    public ApiResponse<List<Court>> courts(@PathVariable String id) {
        return ApiResponse.ok(venueService.courtsFor(id));
    }

    @PostMapping("/{id}/courts")
    public ApiResponse<Map<String, Object>> addCourt(@PathVariable String id, @RequestBody Court court) {
        return ApiResponse.ok(Map.of("court", venueService.addCourt(id, court)));
    }

    @DeleteMapping("/{id}/courts/{courtId}")
    public ApiResponse<Object> deleteCourt(@PathVariable String id, @PathVariable String courtId) {
        venueService.deleteCourt(courtId);
        return ApiResponse.message("Court deactivated");
    }

    @PostMapping("/{id}/slots/generate")
    public ApiResponse<Map<String, Object>> generateSlots(@PathVariable String id) {
        return ApiResponse.ok(venueService.generateSlotsForVenue(id));
    }

    @GetMapping("/{id}/reviews")
    public ApiResponse<Map<String, Object>> reviews(@PathVariable String id,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(venueService.venueReviews(id, page, limit));
    }
}
