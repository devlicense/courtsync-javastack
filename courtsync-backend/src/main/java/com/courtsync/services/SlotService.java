package com.courtsync.services;

import com.courtsync.exceptions.AppException;
import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Court;
import com.courtsync.models.Slot;
import com.courtsync.models.Venue;
import com.courtsync.repositories.CourtRepository;
import com.courtsync.repositories.SlotRepository;
import com.courtsync.repositories.VenueRepository;
import com.courtsync.utils.SlotGenerator;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SlotService {

    private final SlotRepository slotRepository;
    private final CourtRepository courtRepository;
    private final VenueRepository venueRepository;
    private final SlotGenerator slotGenerator;
    private final MongoTemplate mongoTemplate;

    public SlotService(SlotRepository slotRepository,
                       CourtRepository courtRepository,
                       VenueRepository venueRepository,
                       SlotGenerator slotGenerator,
                       MongoTemplate mongoTemplate) {
        this.slotRepository = slotRepository;
        this.courtRepository = courtRepository;
        this.venueRepository = venueRepository;
        this.slotGenerator = slotGenerator;
        this.mongoTemplate = mongoTemplate;
    }

    public List<Slot> byCourt(String courtId, String date) {
        Query q = new Query(Criteria.where("court").is(courtId).and("date").is(date))
            .with(Sort.by(Sort.Direction.ASC, "startTime"));
        return mongoTemplate.find(q, Slot.class);
    }

    public List<Slot> byVenue(String venueId, String startDate, String endDate) {
        Criteria c = Criteria.where("venue").is(venueId).and("date").gte(startDate);
        if (endDate != null) c = c.lte(endDate);
        Query q = new Query(c).with(Sort.by("date", "startTime"));
        return mongoTemplate.find(q, Slot.class);
    }

    public Map<String, Object> generate(String courtId, String startDate, String endDate) {
        Court court = courtRepository.findById(courtId)
            .orElseThrow(() -> new NotFoundException("Court not found"));
        Venue venue = venueRepository.findById(court.getVenue())
            .orElseThrow(() -> new NotFoundException("Venue not found"));

        List<Slot> batch = slotGenerator.generate(court, venue, startDate, endDate);
        List<Slot> created = slotRepository.saveAll(batch);
        return Map.of("slots", created, "count", created.size());
    }

    /**
     * BUG: BE-09 — non-atomic lock. We read the slot, check its status, then
     * save. Two concurrent requests can both observe "available" before
     * either save lands, producing double-locks. Should use a
     * findAndModify-style update with a status precondition
     * (e.g. Mongo's $cond-guarded update or a unique compound index).
     */
    public Slot lock(String slotId, String userId) {
        Slot slot = slotRepository.findById(slotId)
            .orElseThrow(() -> new NotFoundException("Slot not found"));
        if (!"available".equals(slot.getStatus())) {
            throw new AppException("Slot is not available", HttpStatus.CONFLICT);
        }
        slot.setStatus("locked");
        slot.setLockedBy(userId);
        slot.setLockedAt(Instant.now());
        slot.setLockExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
        return slotRepository.save(slot);
    }
}
