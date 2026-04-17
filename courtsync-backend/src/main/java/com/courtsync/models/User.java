package com.courtsync.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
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

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "users")
public class User {

    @Id
    private String id;

    private String name;

    // BUG: BE-01 — email field missing `@Indexed(unique = true)`.
    // Duplicate emails can be inserted. Combined with the plaintext-password bug
    // in AuthService, this makes the auth flow completely insecure.
    private String email;

    @JsonIgnore
    private String password;

    @Builder.Default
    private String phone = "";

    @Builder.Default
    private String role = "player";  // player | owner | admin

    @Builder.Default
    private String avatar = "";

    @Builder.Default
    private Boolean isVerified = false;

    @Builder.Default
    private Boolean onboardingComplete = false;

    @JsonIgnore
    private String resetPasswordToken;

    @JsonIgnore
    private Instant resetPasswordExpiry;

    @JsonIgnore
    private String refreshToken;

    @Builder.Default
    private Preferences preferences = new Preferences(true, true);

    @CreatedDate
    @Field("createdAt")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updatedAt")
    private Instant updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Preferences {
        private Boolean notifications = true;
        private Boolean emailUpdates = true;
    }
}
