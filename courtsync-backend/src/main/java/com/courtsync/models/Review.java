package com.courtsync.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "reviews")
@CompoundIndexes({
    @CompoundIndex(name = "venue_createdAt", def = "{'venue': 1, 'createdAt': -1}"),
    @CompoundIndex(name = "user_venue", def = "{'user': 1, 'venue': 1}")
})
public class Review {

    @Id
    private String id;

    private String user;     // User id
    private String venue;    // Venue id
    private String booking;  // Booking id (optional)

    private Integer rating;   // 1..5
    private String comment;

    @Builder.Default
    private Boolean isVisible = true;

    @Builder.Default
    private Boolean isFlagged = false;

    private String flaggedBy;   // User id
    @Builder.Default
    private String flagReason = "";

    private String moderatedBy; // User id
    @Builder.Default
    private String moderationNote = "";

    @CreatedDate
    @Field("createdAt")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updatedAt")
    private Instant updatedAt;
}
