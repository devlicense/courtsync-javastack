package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.models.Venue;
import com.courtsync.repositories.BookingRepository;
import com.courtsync.repositories.SlotRepository;
import com.courtsync.repositories.VenueRepository;
import com.courtsync.security.RoleGuard;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.DateOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final VenueRepository venueRepository;
    private final BookingRepository bookingRepository;
    private final SlotRepository slotRepository;
    private final MongoTemplate mongoTemplate;
    private final RoleGuard roleGuard;

    public AnalyticsController(VenueRepository venueRepository,
                               BookingRepository bookingRepository,
                               SlotRepository slotRepository,
                               MongoTemplate mongoTemplate,
                               RoleGuard roleGuard) {
        this.venueRepository = venueRepository;
        this.bookingRepository = bookingRepository;
        this.slotRepository = slotRepository;
        this.mongoTemplate = mongoTemplate;
        this.roleGuard = roleGuard;
    }

    @GetMapping("/owner/revenue")
    public ApiResponse<Map<String, Object>> ownerRevenue() {
        List<String> venueIds = venueRepository.findByOwner(roleGuard.currentUserId())
            .stream().map(Venue::getId).toList();

        Aggregation agg = Aggregation.newAggregation(
            Aggregation.lookup("bookings", "booking", "_id", "booking"),
            Aggregation.unwind("booking"),
            Aggregation.match(Criteria.where("booking.venue").in(venueIds).and("status").is("completed")),
            Aggregation.project()
                .and(DateOperators.DateToString.dateOf("createdAt").toString("%Y-%m-%d")).as("day")
                .and("amount").as("amount"),
            Aggregation.group("day").sum("amount").as("total").count().as("count"),
            Aggregation.sort(Sort.by(Sort.Direction.ASC, "_id")),
            Aggregation.limit(30)
        );
        AggregationResults<Document> res = mongoTemplate.aggregate(agg, "payments", Document.class);

        double totalRevenue = res.getMappedResults().stream()
            .mapToDouble(d -> {
                Object t = d.get("total");
                return t instanceof Number n ? n.doubleValue() : 0.0;
            })
            .sum();

        return ApiResponse.ok(Map.of("revenue", res.getMappedResults(), "totalRevenue", totalRevenue));
    }

    @GetMapping("/owner/bookings")
    public ApiResponse<Map<String, Object>> ownerBookings() {
        List<String> venueIds = venueRepository.findByOwner(roleGuard.currentUserId())
            .stream().map(Venue::getId).toList();

        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("venue").in(venueIds)),
            Aggregation.project()
                .and(DateOperators.DateToString.dateOf("createdAt").toString("%Y-%m-%d")).as("day"),
            Aggregation.group("day").count().as("count"),
            Aggregation.sort(Sort.by(Sort.Direction.ASC, "_id")),
            Aggregation.limit(30)
        );
        AggregationResults<Document> res = mongoTemplate.aggregate(agg, "bookings", Document.class);
        return ApiResponse.ok(Map.of("bookings", res.getMappedResults()));
    }

    @GetMapping("/owner/peak-hours")
    public ApiResponse<Map<String, Object>> ownerPeakHours() {
        List<String> venueIds = venueRepository.findByOwner(roleGuard.currentUserId())
            .stream().map(Venue::getId).toList();

        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("venue").in(venueIds).and("status").in("confirmed", "completed")),
            Aggregation.group("startTime").count().as("count"),
            Aggregation.sort(Sort.by(Sort.Direction.DESC, "count"))
        );
        AggregationResults<Document> res = mongoTemplate.aggregate(agg, "bookings", Document.class);
        return ApiResponse.ok(Map.of("peakHours", res.getMappedResults()));
    }

    @GetMapping("/owner/occupancy")
    public ApiResponse<Map<String, Object>> ownerOccupancy() {
        List<String> venueIds = venueRepository.findByOwner(roleGuard.currentUserId())
            .stream().map(Venue::getId).toList();
        if (venueIds.isEmpty()) {
            return ApiResponse.ok(Map.of("totalSlots", 0, "bookedSlots", 0, "occupancyRate", 0.0));
        }
        long totalSlots = slotRepository.countByVenueIn(venueIds);
        long bookedSlots = slotRepository.countByVenueInAndStatus(venueIds, "booked");
        double occupancyRate = totalSlots > 0
            ? Math.round(((double) bookedSlots / totalSlots) * 1000.0) / 10.0
            : 0.0;
        return ApiResponse.ok(Map.of(
            "totalSlots", totalSlots,
            "bookedSlots", bookedSlots,
            "occupancyRate", occupancyRate
        ));
    }

    @GetMapping("/owner/venues")
    public ApiResponse<Map<String, Object>> ownerVenues() {
        List<Venue> venues = venueRepository.findByOwnerAndIsActive(roleGuard.currentUserId(), true);
        return ApiResponse.ok(Map.of("venues", venues));
    }
}
