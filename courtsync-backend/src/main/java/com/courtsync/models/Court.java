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
@Document(collection = "courts")
@CompoundIndexes({
    @CompoundIndex(name = "venue_name_unique", def = "{'venue': 1, 'name': 1}", unique = true)
})
public class Court {

    @Id
    private String id;

    private String venue;  // Venue id

    private String name;

    @Builder.Default
    private String type = "doubles";  // singles | doubles | multi

    @Builder.Default
    private String surface = "synthetic";  // wooden | synthetic | cement | mat

    @Builder.Default
    private Boolean isActive = true;

    @CreatedDate
    @Field("createdAt")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updatedAt")
    private Instant updatedAt;
}
