package com.courtsync.repositories;

import com.courtsync.models.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends MongoRepository<User, String> {
    Optional<User> findByEmail(String email);
    Optional<User> findByRefreshToken(String refreshToken);
    Optional<User> findByResetPasswordToken(String token);
    List<User> findByRole(String role);
    long countByRole(String role);
}
