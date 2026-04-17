package com.courtsync.repositories;

import com.courtsync.models.SplitPayment;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SplitPaymentRepository extends MongoRepository<SplitPayment, String> {
}
