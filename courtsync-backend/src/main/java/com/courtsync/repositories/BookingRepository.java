package com.courtsync.repositories;

import com.courtsync.models.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface BookingRepository extends MongoRepository<Booking, String> {
    Page<Booking> findByUser(String userId, Pageable pageable);
    Page<Booking> findByUserAndStatus(String userId, String status, Pageable pageable);
    long countByUser(String userId);
    long countByUserAndStatus(String userId, String status);
    long countByUserAndStatusInAndBookingDateGreaterThanEqual(String userId, List<String> statuses, String date);
    List<Booking> findByVenueIn(List<String> venueIds);
}
