package com.courtsync.services;

import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Review;
import com.courtsync.repositories.ReviewRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final MongoTemplate mongoTemplate;

    public ReviewService(ReviewRepository reviewRepository, MongoTemplate mongoTemplate) {
        this.reviewRepository = reviewRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public Review create(String userId, String venueId, String bookingId, Integer rating, String comment) {
        Review r = Review.builder()
            .user(userId)
            .venue(venueId)
            .booking(bookingId)
            .rating(rating)
            .comment(comment)
            .build();
        return reviewRepository.save(r);
    }

    public Map<String, Object> byVenue(String venueId, int page, int limit, String sort) {
        List<Review> all = reviewRepository.findByVenue(venueId);
        double avg = all.isEmpty() ? 0.0 : all.stream().mapToInt(Review::getRating).average().orElse(0.0);

        Comparator<Review> cmp = Comparator.comparing(Review::getCreatedAt,
            Comparator.nullsLast(Comparator.reverseOrder()));
        if (sort != null && sort.startsWith("createdAt")) {
            cmp = Comparator.comparing(Review::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        }

        List<Review> paged = all.stream()
            .sorted(cmp)
            .skip((long) (page - 1) * limit)
            .limit(limit)
            .toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("reviews", paged);
        out.put("avgRating", Math.round(avg * 10.0) / 10.0);
        out.put("total", all.size());
        out.put("pagination", Map.of("page", page, "limit", limit, "total", all.size()));
        return out;
    }

    public List<Review> search(String q) {
        Query query = new Query(Criteria.where("comment").regex(q == null ? "" : q, "i"))
            .with(Sort.by(Sort.Direction.DESC, "createdAt"))
            .limit(20);
        return mongoTemplate.find(query, Review.class);
    }

    public Review flag(String reviewId, String userId, String reason) {
        Review r = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new NotFoundException("Review not found"));
        r.setIsFlagged(true);
        r.setFlaggedBy(userId);
        r.setFlagReason(reason != null ? reason : "");
        return reviewRepository.save(r);
    }

    public Review moderate(String reviewId, String action, String note, String moderatorId) {
        Review r = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new NotFoundException("Review not found"));
        if ("hide".equalsIgnoreCase(action)) {
            r.setIsVisible(false);
        } else if ("approve".equalsIgnoreCase(action)) {
            r.setIsFlagged(false);
            r.setIsVisible(true);
        }
        r.setModeratedBy(moderatorId);
        r.setModerationNote(note != null ? note : "");
        return reviewRepository.save(r);
    }
}
