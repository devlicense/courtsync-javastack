package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.models.Venue;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final MongoTemplate mongoTemplate;

    public SearchController(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @GetMapping("/venues")
    public ApiResponse<Map<String, Object>> venues(@RequestParam(required = false) String q,
                                                   @RequestParam(required = false) String city,
                                                   @RequestParam(required = false) Double lat,
                                                   @RequestParam(required = false) Double lng,
                                                   @RequestParam(required = false) Double radius,
                                                   @RequestParam(required = false) Double minPrice,
                                                   @RequestParam(required = false) Double maxPrice,
                                                   @RequestParam(required = false) String amenities,
                                                   @RequestParam(defaultValue = "-avgRating") String sort,
                                                   @RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int limit) {
        Query query = new Query(Criteria.where("isActive").is(true));

        if (q != null && !q.isBlank()) {
            query.addCriteria(Criteria.where("name").regex(q, "i"));
        }
        if (city != null && !city.isBlank()) {
            query.addCriteria(Criteria.where("address.city").regex(city, "i"));
        }
        if (minPrice != null || maxPrice != null) {
            Criteria c = Criteria.where("basePrice");
            if (minPrice != null) c = c.gte(minPrice);
            if (maxPrice != null) c = c.lte(maxPrice);
            query.addCriteria(c);
        }
        if (amenities != null && !amenities.isBlank()) {
            query.addCriteria(Criteria.where("amenities").all((Object[]) amenities.split(",")));
        }

        // NOTE: geo search (lat/lng/radius) is intentionally not implemented
        // because the Venue.location field is missing its geospatial index
        // (see BE-23 on the Venue model). Adding $near here without the
        // index would throw, so the params are accepted but unused.

        long total = mongoTemplate.count(query, Venue.class);
        Sort.Direction dir = sort.startsWith("-") ? Sort.Direction.DESC : Sort.Direction.ASC;
        String field = sort.startsWith("-") ? sort.substring(1) : sort;
        query.with(org.springframework.data.domain.PageRequest.of(Math.max(0, page - 1), limit, Sort.by(dir, field)));

        List<Venue> venues = mongoTemplate.find(query, Venue.class);

        Map<String, Object> pagination = new LinkedHashMap<>();
        pagination.put("page", page);
        pagination.put("limit", limit);
        pagination.put("total", total);
        pagination.put("pages", (int) Math.ceil((double) total / limit));

        return ApiResponse.ok(Map.of("venues", venues, "pagination", pagination));
    }

    @GetMapping("/similar/{venueId}")
    public ApiResponse<Map<String, Object>> similar(@PathVariable String venueId) {
        return ApiResponse.ok(Map.of("venues", List.of()));
    }
}
