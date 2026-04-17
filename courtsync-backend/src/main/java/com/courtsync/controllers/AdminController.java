package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.*;
import com.courtsync.repositories.*;
import com.courtsync.security.RoleGuard;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.DateOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BUG: BE-14 — every handler here is missing its role guard.
 * These endpoints are only reachable by authenticated users because of the
 * Security config, but any logged-in user (including players) can call them.
 * Each handler should have @PreAuthorize("hasRole('ADMIN')") on it.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final VenueRepository venueRepository;
    private final ReviewRepository reviewRepository;
    private final MongoTemplate mongoTemplate;
    private final RoleGuard roleGuard;

    public AdminController(UserRepository userRepository,
                           BookingRepository bookingRepository,
                           PaymentRepository paymentRepository,
                           VenueRepository venueRepository,
                           ReviewRepository reviewRepository,
                           MongoTemplate mongoTemplate,
                           RoleGuard roleGuard) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.venueRepository = venueRepository;
        this.reviewRepository = reviewRepository;
        this.mongoTemplate = mongoTemplate;
        this.roleGuard = roleGuard;
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        long totalUsers = userRepository.count();
        long totalBookings = bookingRepository.count();
        long totalVenues = venueRepository.countByIsActive(true);

        AggregationResults<Document> res = mongoTemplate.aggregate(
            Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").is("completed")),
                Aggregation.group().sum("amount").as("total")
            ),
            "payments",
            Document.class
        );
        Number total = res.getMappedResults().isEmpty() ? 0 : (Number) res.getMappedResults().get(0).get("total");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalUsers", totalUsers);
        out.put("totalBookings", totalBookings);
        out.put("totalVenues", totalVenues);
        out.put("totalRevenue", total == null ? 0 : total);
        return ApiResponse.ok(out);
    }

    @GetMapping("/revenue")
    public ApiResponse<Map<String, Object>> revenue() {
        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("status").is("completed")),
            Aggregation.project()
                .and(DateOperators.DateToString.dateOf("createdAt").toString("%Y-%m-%d")).as("day")
                .and("amount").as("amount"),
            Aggregation.group("day").sum("amount").as("total").count().as("count"),
            Aggregation.sort(Sort.by(Sort.Direction.ASC, "_id")),
            Aggregation.limit(30)
        );
        AggregationResults<Document> res = mongoTemplate.aggregate(agg, "payments", Document.class);
        return ApiResponse.ok(Map.of("revenue", res.getMappedResults()));
    }

    @GetMapping("/bookings")
    public ApiResponse<Map<String, Object>> bookings() {
        Aggregation agg = Aggregation.newAggregation(
            Aggregation.project()
                .and(DateOperators.DateToString.dateOf("createdAt").toString("%Y-%m-%d")).as("day"),
            Aggregation.group("day").count().as("count"),
            Aggregation.sort(Sort.by(Sort.Direction.ASC, "_id")),
            Aggregation.limit(30)
        );
        AggregationResults<Document> res = mongoTemplate.aggregate(agg, "bookings", Document.class);
        return ApiResponse.ok(Map.of("bookings", res.getMappedResults()));
    }

    @GetMapping("/users")
    public ApiResponse<Map<String, Object>> users(@RequestParam(required = false) String role,
                                                  @RequestParam(required = false) String search,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "20") int limit) {
        Query q = new Query();
        if (role != null && !role.isBlank()) q.addCriteria(Criteria.where("role").is(role));
        if (search != null && !search.isBlank()) {
            q.addCriteria(new Criteria().orOperator(
                Criteria.where("name").regex(search, "i"),
                Criteria.where("email").regex(search, "i")
            ));
        }
        long total = mongoTemplate.count(q, User.class);
        q.with(org.springframework.data.domain.PageRequest.of(Math.max(0, page - 1), limit,
            Sort.by(Sort.Direction.DESC, "createdAt")));
        List<User> users = mongoTemplate.find(q, User.class);

        return ApiResponse.ok(Map.of(
            "users", users,
            "pagination", Map.of("page", page, "limit", limit, "total", total)
        ));
    }

    @PutMapping("/users/{id}")
    public ApiResponse<Map<String, Object>> updateUser(@PathVariable String id,
                                                       @RequestBody Map<String, Object> body) {
        User u = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        if (body.containsKey("role")) u.setRole((String) body.get("role"));
        if (body.containsKey("isVerified")) u.setIsVerified((Boolean) body.get("isVerified"));
        return ApiResponse.ok(Map.of("user", userRepository.save(u)));
    }

    @PutMapping("/users/{id}/role")
    public ApiResponse<Map<String, Object>> updateRole(@PathVariable String id,
                                                       @RequestBody Map<String, String> body) {
        User u = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        u.setRole(body.get("role"));
        return ApiResponse.ok(Map.of("user", userRepository.save(u)));
    }

    @GetMapping("/reviews")
    public ApiResponse<List<Review>> reviews(@RequestParam(required = false) String flagged) {
        if ("true".equalsIgnoreCase(flagged)) {
            return ApiResponse.ok(reviewRepository.findByIsFlagged(true));
        }
        return ApiResponse.ok(reviewRepository.findAll());
    }

    @PutMapping("/reviews/{id}/approve")
    public ApiResponse<Map<String, Object>> approveReview(@PathVariable String id) {
        Review r = reviewRepository.findById(id).orElseThrow(() -> new NotFoundException("Review not found"));
        r.setIsFlagged(false);
        r.setIsVisible(true);
        r.setModeratedBy(roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("review", reviewRepository.save(r)));
    }

    @PutMapping("/reviews/{id}/hide")
    public ApiResponse<Map<String, Object>> hideReview(@PathVariable String id) {
        Review r = reviewRepository.findById(id).orElseThrow(() -> new NotFoundException("Review not found"));
        r.setIsFlagged(false);
        r.setIsVisible(false);
        r.setModeratedBy(roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("review", reviewRepository.save(r)));
    }

    @GetMapping("/peak-hours")
    public ApiResponse<Map<String, Object>> peakHours() {
        AggregationResults<Document> res = mongoTemplate.aggregate(
            Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").in("confirmed", "completed")),
                Aggregation.group("startTime").count().as("count"),
                Aggregation.sort(Sort.by(Sort.Direction.DESC, "count"))
            ),
            "bookings",
            Document.class
        );
        return ApiResponse.ok(Map.of("peakHours", res.getMappedResults()));
    }

    @GetMapping("/top-venues")
    public ApiResponse<Map<String, Object>> topVenues() {
        AggregationResults<Document> res = mongoTemplate.aggregate(
            Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").in("confirmed", "completed")),
                Aggregation.group("venue")
                    .count().as("bookingCount")
                    .sum("totalAmount").as("revenue"),
                Aggregation.sort(Sort.by(Sort.Direction.DESC, "bookingCount")),
                Aggregation.limit(10)
            ),
            "bookings",
            Document.class
        );
        return ApiResponse.ok(Map.of("topVenues", res.getMappedResults()));
    }

    @GetMapping("/audit-logs")
    public ApiResponse<Map<String, Object>> auditLogs() {
        return ApiResponse.ok(Map.of("logs", List.of(), "total", 0));
    }

    @GetMapping("/webhooks")
    public ApiResponse<Map<String, Object>> webhooks() {
        return ApiResponse.ok(Map.of("logs", List.of(), "total", 0));
    }
}
