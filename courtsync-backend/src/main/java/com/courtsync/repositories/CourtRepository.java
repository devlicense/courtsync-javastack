package com.courtsync.repositories;

import com.courtsync.models.Court;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CourtRepository extends MongoRepository<Court, String> {
    List<Court> findByVenue(String venueId);
    List<Court> findByVenueAndIsActive(String venueId, Boolean isActive);
}
