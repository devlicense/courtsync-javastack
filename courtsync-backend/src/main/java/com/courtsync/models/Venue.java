package com.courtsync.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "venues")
public class Venue {

    @Id
    private String id;

    private String name;

    @Builder.Default
    private String description = "";

    private String owner;  // User id

    private Address address;

    // BUG: BE-23 — location field missing @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE).
    // Without this index, $near / $geoWithin queries silently fail or return empty.
    private GeoPoint location;

    @Builder.Default
    private String phone = "";

    @Builder.Default
    private String email = "";

    @Builder.Default
    private List<String> photos = new ArrayList<>();

    @Builder.Default
    private List<String> amenities = new ArrayList<>();

    @Builder.Default
    private OperatingHours operatingHours = new OperatingHours("06:00", "22:00");

    private Double basePrice;

    @Builder.Default
    private Boolean isActive = true;

    @Builder.Default
    private Boolean isUnderMaintenance = false;

    @Builder.Default
    private Double avgRating = 0.0;

    @Builder.Default
    private Integer totalReviews = 0;

    @Builder.Default
    private Integer totalBookings = 0;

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
    public static class Address {
        private String street;
        private String city;
        private String state;
        private String zipCode;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class GeoPoint {
        @Builder.Default
        private String type = "Point";
        @Builder.Default
        private List<Double> coordinates = List.of(0.0, 0.0); // [lng, lat]
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OperatingHours {
        @Builder.Default
        private String open = "06:00";
        @Builder.Default
        private String close = "22:00";
    }
}
