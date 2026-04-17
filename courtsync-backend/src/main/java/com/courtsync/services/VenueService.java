package com.courtsync.services;

import com.courtsync.exceptions.AppException;
import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Court;
import com.courtsync.models.Review;
import com.courtsync.models.Slot;
import com.courtsync.models.Venue;
import com.courtsync.repositories.*;
import com.courtsync.utils.SlotGenerator;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class VenueService {

    private final VenueRepository venueRepository;
    private final CourtRepository courtRepository;
    private final ReviewRepository reviewRepository;
    private final SlotRepository slotRepository;
    private final MongoTemplate mongoTemplate;
    private final SlotGenerator slotGenerator;

    public VenueService(VenueRepository venueRepository,
                        CourtRepository courtRepository,
                        ReviewRepository reviewRepository,
                        SlotRepository slotRepository,
                        MongoTemplate mongoTemplate,
                        SlotGenerator slotGenerator) {
        this.venueRepository = venueRepository;
        this.courtRepository = courtRepository;
        this.reviewRepository = reviewRepository;
        this.slotRepository = slotRepository;
        this.mongoTemplate = mongoTemplate;
        this.slotGenerator = slotGenerator;
    }

    public Map<String, Object> list(String city, Double minPrice, Double maxPrice,
                                    String amenities, String search,
                                    int page, int limit, String sort) {
        Query query = new Query();
        query.addCriteria(Criteria.where("isActive").is(true));

        if (search != null && !search.isBlank()) {
            query.addCriteria(Criteria.where("name").regex(search, "i"));
        }

        // BUG: BE-05 — literal "Mumbai" instead of the requested city. The UI
        // offers a city dropdown but every query is forced to Mumbai.
        if (city != null && !city.isBlank()) {
            query.addCriteria(Criteria.where("address.city").is("Mumbai"));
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

        long total = mongoTemplate.count(query, Venue.class);

        Sort.Direction dir = sort != null && sort.startsWith("-") ? Sort.Direction.DESC : Sort.Direction.ASC;
        String sortField = sort != null && sort.startsWith("-") ? sort.substring(1) : (sort != null ? sort : "createdAt");
        query.with(PageRequest.of(Math.max(0, page - 1), limit, Sort.by(dir, sortField)));

        List<Venue> venues = mongoTemplate.find(query, Venue.class);

        Map<String, Object> pagination = new LinkedHashMap<>();
        pagination.put("page", page);
        pagination.put("limit", limit);
        pagination.put("total", total);
        pagination.put("pages", (int) Math.ceil((double) total / limit));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("venues", venues);
        out.put("pagination", pagination);
        return out;
    }

    public Map<String, Object> get(String venueId) {
        Venue venue = venueRepository.findById(venueId)
            .orElseThrow(() -> new NotFoundException("Venue not found"));

        List<Review> allReviews = reviewRepository.findByVenue(venueId);
        double avg = allReviews.isEmpty()
            ? 0.0
            : allReviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
        venue.setAvgRating(Math.round(avg * 10.0) / 10.0);
        venue.setTotalReviews(allReviews.size());
        venueRepository.save(venue);

        List<Review> reviews = allReviews.stream()
            .sorted(Comparator.comparing(Review::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .limit(10)
            .toList();

        List<Court> courts = courtRepository.findByVenueAndIsActive(venueId, true);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("venue", venue);
        out.put("reviews", reviews);
        out.put("courts", courts);
        return out;
    }

    public Venue create(Venue venue, String ownerId) {
        venue.setOwner(ownerId);
        return venueRepository.save(venue);
    }

    public Venue update(String venueId, Map<String, Object> updates) {
        Venue venue = venueRepository.findById(venueId)
            .orElseThrow(() -> new NotFoundException("Venue not found"));
        // Shallow update — only the fields the UI typically edits.
        if (updates.containsKey("name")) venue.setName((String) updates.get("name"));
        if (updates.containsKey("description")) venue.setDescription((String) updates.get("description"));
        if (updates.containsKey("phone")) venue.setPhone((String) updates.get("phone"));
        if (updates.containsKey("email")) venue.setEmail((String) updates.get("email"));
        if (updates.containsKey("basePrice")) venue.setBasePrice(((Number) updates.get("basePrice")).doubleValue());
        if (updates.containsKey("isActive")) venue.setIsActive((Boolean) updates.get("isActive"));
        if (updates.containsKey("isUnderMaintenance")) venue.setIsUnderMaintenance((Boolean) updates.get("isUnderMaintenance"));
        return venueRepository.save(venue);
    }

    public void softDelete(String venueId) {
        Venue venue = venueRepository.findById(venueId)
            .orElseThrow(() -> new NotFoundException("Venue not found"));
        venue.setIsActive(false);
        venueRepository.save(venue);
    }

    public List<Court> courtsFor(String venueId) {
        return courtRepository.findByVenueAndIsActive(venueId, true);
    }

    public Court addCourt(String venueId, Court court) {
        court.setVenue(venueId);
        return courtRepository.save(court);
    }

    public void deleteCourt(String courtId) {
        Court c = courtRepository.findById(courtId)
            .orElseThrow(() -> new NotFoundException("Court not found"));
        c.setIsActive(false);
        courtRepository.save(c);
    }

    public Map<String, Object> generateSlotsForVenue(String venueId) {
        Venue venue = venueRepository.findById(venueId)
            .orElseThrow(() -> new NotFoundException("Venue not found"));
        List<Court> courts = courtRepository.findByVenueAndIsActive(venueId, true);
        if (courts.isEmpty()) {
            throw new AppException("No courts found for this venue", HttpStatus.BAD_REQUEST);
        }

        String startDate = LocalDate.now().toString();
        String endDate = LocalDate.now().plusDays(7).toString();

        List<Slot> batched = new ArrayList<>();
        for (Court c : courts) {
            batched.addAll(slotGenerator.generate(c, venue, startDate, endDate));
        }
        List<Slot> created = slotRepository.saveAll(batched);
        return Map.of("slots", created, "count", created.size());
    }

    public Map<String, Object> venueReviews(String venueId, int page, int limit) {
        List<Review> all = reviewRepository.findByVenue(venueId);
        double avg = all.isEmpty()
            ? 0.0
            : all.stream().mapToInt(Review::getRating).average().orElse(0.0);

        List<Review> page1 = all.stream()
            .sorted(Comparator.comparing(Review::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .skip((long) (page - 1) * limit)
            .limit(limit)
            .toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("reviews", page1);
        out.put("avgRating", Math.round(avg * 10.0) / 10.0);
        out.put("total", all.size());
        out.put("pagination", Map.of("page", page, "limit", limit, "total", all.size()));
        return out;
    }
}
