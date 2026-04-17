package com.courtsync.repositories;

import com.courtsync.models.Slot;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SlotRepository extends MongoRepository<Slot, String> {
    List<Slot> findByCourtAndDate(String courtId, String date);
    List<Slot> findByVenueAndDateBetween(String venueId, String startDate, String endDate);
    List<Slot> findByVenueAndDateGreaterThanEqual(String venueId, String startDate);
    Optional<Slot> findByCourtAndDateAndStartTime(String courtId, String date, String startTime);
    long countByVenueIn(List<String> venueIds);
    long countByVenueInAndStatus(List<String> venueIds, String status);
}
