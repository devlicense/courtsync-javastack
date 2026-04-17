package com.courtsync.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "slots")
public class Slot {

    @Id
    private String id;

    private String court;   // Court id
    private String venue;   // Venue id

    private String date;        // YYYY-MM-DD
    private String startTime;   // HH:mm
    private String endTime;     // HH:mm

    private Double price;
    private Double basePrice;

    @Indexed
    @Builder.Default
    private String status = "available"; // available | locked | booked | maintenance

    private String lockedBy;   // User id
    private Instant lockedAt;
    private Instant lockExpiresAt;

    @CreatedDate
    @Field("createdAt")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updatedAt")
    private Instant updatedAt;
}
