package com.courtsync.repositories;

import com.courtsync.models.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    Page<Notification> findByUser(String userId, Pageable pageable);
    Page<Notification> findByUserAndIsRead(String userId, Boolean isRead, Pageable pageable);
    long countByUser(String userId);
    long countByUserAndIsRead(String userId, Boolean isRead);
}
