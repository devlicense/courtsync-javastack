package com.courtsync.repositories;

import com.courtsync.models.Venue;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface VenueRepository extends MongoRepository<Venue, String> {
    List<Venue> findByOwner(String ownerId);
    List<Venue> findByOwnerAndIsActive(String ownerId, Boolean isActive);
    long countByIsActive(Boolean isActive);
}
