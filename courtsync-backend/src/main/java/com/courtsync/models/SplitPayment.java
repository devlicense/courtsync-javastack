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
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "split_payments")
public class SplitPayment {

    @Id
    private String id;

    @Indexed
    private String booking;   // Booking id

    @Indexed
    private String initiator; // User id

    private Double totalAmount;
    private Integer splitCount;
    private Double perPersonAmount;

    @Builder.Default
    private List<Participant> participants = new ArrayList<>();

    @Builder.Default
    private String status = "pending"; // pending | partially_paid | completed | expired | cancelled

    private Instant expiresAt;

    @CreatedDate
    @Field("createdAt")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updatedAt")
    private Instant updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Participant {
        private String user;    // User id
        private String email;
        @Builder.Default
        private String status = "pending"; // pending | paid | declined | expired
        private Instant paidAt;
        private String paymentId;
    }
}
