package com.courtsync.repositories;

import com.courtsync.models.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReviewRepository extends MongoRepository<Review, String> {
    List<Review> findByVenue(String venueId);
    Page<Review> findByVenue(String venueId, Pageable pageable);
    long countByVenue(String venueId);
    List<Review> findByIsFlagged(Boolean isFlagged);
    List<Review> findTop20ByCommentRegex(String regex);
}
