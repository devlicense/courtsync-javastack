package com.courtsync.repositories;

import com.courtsync.models.MockEmail;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface MockEmailRepository extends MongoRepository<MockEmail, String> {
    Page<MockEmail> findByTo(String to, Pageable pageable);
    Page<MockEmail> findByType(String type, Pageable pageable);
}
