package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.models.User;
import com.courtsync.repositories.BookingRepository;
import com.courtsync.repositories.UserRepository;
import com.courtsync.security.RoleGuard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final RoleGuard roleGuard;

    public UserController(UserRepository userRepository,
                          BookingRepository bookingRepository,
                          RoleGuard roleGuard) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.roleGuard = roleGuard;
    }

    @GetMapping("/profile")
    public ApiResponse<Map<String, Object>> profile() {
        Optional<User> u = userRepository.findById(roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("user", u.orElse(null)));
    }

    @GetMapping("/bookings/stats")
    public ApiResponse<Map<String, Object>> bookingStats() {
        String userId = roleGuard.currentUserId();
        String today = LocalDate.now().toString();
        long upcoming = bookingRepository.countByUserAndStatusInAndBookingDateGreaterThanEqual(
            userId, List.of("confirmed", "pending"), today);
        long total = bookingRepository.countByUser(userId);
        long completed = bookingRepository.countByUserAndStatus(userId, "completed");

        return ApiResponse.ok(Map.of(
            "upcoming", upcoming,
            "total", total,
            "completed", completed
        ));
    }
}
