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
import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "payments")
public class Payment {

    @Id
    private String id;

    @Indexed
    private String booking;  // Booking id

    @Indexed
    private String user;     // User id

    private Double amount;

    @Builder.Default
    private String currency = "INR";

    @Builder.Default
    private String status = "pending"; // pending | completed | failed | refunded

    @Builder.Default
    private String method = "card"; // card | upi | wallet | net_banking

    @Indexed
    @Builder.Default
    private String gatewayOrderId = "";

    @Builder.Default
    private String gatewayPaymentId = "";

    @Builder.Default
    private String gatewaySignature = "";

    @Builder.Default
    private String refundId = "";

    @Builder.Default
    private Double refundAmount = 0.0;

    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();

    @CreatedDate
    @Field("createdAt")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updatedAt")
    private Instant updatedAt;
}
