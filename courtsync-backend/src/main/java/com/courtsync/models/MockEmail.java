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
import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "mock_emails")
@CompoundIndexes({
    @CompoundIndex(name = "to_createdAt", def = "{'to': 1, 'createdAt': -1}")
})
public class MockEmail {

    @Id
    private String id;

    private String to;

    @Builder.Default
    private String from = "noreply@courtsync.com";

    private String subject;
    private String body;

    private String type; // welcome | booking_confirmation | ...

    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();

    @CreatedDate
    @Field("createdAt")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updatedAt")
    private Instant updatedAt;
}
