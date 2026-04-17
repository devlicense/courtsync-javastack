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
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "bookings")
@CompoundIndexes({
    // BUG: BE-10 — missing unique compound index on {slot:1, status:1}.
    // The following indexes exist, but without the unique constraint two
    // users can create two confirmed bookings for the same slot.
    @CompoundIndex(name = "user_status", def = "{'user': 1, 'status': 1}"),
    @CompoundIndex(name = "venue_date", def = "{'venue': 1, 'bookingDate': 1}")
})
public class Booking {

    @Id
    private String id;

    private String user;    // User id
    private String venue;   // Venue id
    private String court;   // Court id
    private String slot;    // Slot id

    @Builder.Default
    private String status = "pending"; // pending | locked | confirmed | completed | cancelled

    private Double totalAmount;

    @Builder.Default
    private String paymentStatus = "pending"; // pending | paid | refunded | partially_refunded | failed

    private String bookingDate;  // YYYY-MM-DD
    private String startTime;    // HH:mm
    private String endTime;      // HH:mm

    @Builder.Default
    private Boolean isRecurring = false;

    @Builder.Default
    private Integer recurringWeeks = 0;

    private Integer recurringDay;  // 0-6

    private String parentBooking;  // Booking id

    @Builder.Default
    private String cancellationReason = "";

    @Builder.Default
    private Double refundAmount = 0.0;

    @Builder.Default
    private Double refundPercentage = 0.0;

    @Builder.Default
    private List<String> players = new ArrayList<>();  // User ids

    @Builder.Default
    private String notes = "";

    @CreatedDate
    @Field("createdAt")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updatedAt")
    private Instant updatedAt;
}
