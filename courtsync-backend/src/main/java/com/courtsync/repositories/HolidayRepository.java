package com.courtsync.repositories;

import com.courtsync.models.Holiday;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface HolidayRepository extends MongoRepository<Holiday, String> {
    Optional<Holiday> findByDate(String date);
}
