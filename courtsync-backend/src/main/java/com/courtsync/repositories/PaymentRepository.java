package com.courtsync.repositories;

import com.courtsync.models.Payment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PaymentRepository extends MongoRepository<Payment, String> {
    Optional<Payment> findByGatewayOrderId(String orderId);
}
