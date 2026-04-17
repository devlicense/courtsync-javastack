package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.models.Review;
import com.courtsync.security.RoleGuard;
import com.courtsync.services.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final RoleGuard roleGuard;

    public ReviewController(ReviewService reviewService, RoleGuard roleGuard) {
        this.reviewService = reviewService;
        this.roleGuard = roleGuard;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@RequestBody Map<String, Object> body) {
        Review r = reviewService.create(
            roleGuard.currentUserId(),
            (String) body.get("venueId"),
            (String) body.get("bookingId"),
            ((Number) body.get("rating")).intValue(),
            (String) body.get("comment"));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(Map.of("review", r)));
    }

    @GetMapping("/venue/{venueId}")
    public ApiResponse<Map<String, Object>> byVenue(@PathVariable String venueId,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int limit,
                                                    @RequestParam(defaultValue = "-createdAt") String sort) {
        return ApiResponse.ok(reviewService.byVenue(venueId, page, limit, sort));
    }

    @GetMapping("/search")
    public ApiResponse<Map<String, Object>> search(@RequestParam(required = false) String q) {
        return ApiResponse.ok(Map.of("reviews", reviewService.search(q)));
    }

    @PostMapping("/{id}/flag")
    public ApiResponse<Map<String, Object>> flag(@PathVariable String id,
                                                 @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        return ApiResponse.ok(Map.of("review", reviewService.flag(id, roleGuard.currentUserId(), reason)));
    }

    @PutMapping("/{id}/moderate")
    public ApiResponse<Map<String, Object>> moderate(@PathVariable String id,
                                                     @RequestBody Map<String, String> body) {
        Review r = reviewService.moderate(id, body.get("action"), body.get("note"), roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("review", r));
    }
}
