package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.dto.booking.CancelBookingRequest;
import com.courtsync.dto.booking.CreateBookingRequest;
import com.courtsync.dto.booking.RecurringBookingRequest;
import com.courtsync.models.Booking;
import com.courtsync.security.RoleGuard;
import com.courtsync.services.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final RoleGuard roleGuard;

    public BookingController(BookingService bookingService, RoleGuard roleGuard) {
        this.bookingService = bookingService;
        this.roleGuard = roleGuard;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@RequestBody CreateBookingRequest req) {
        Booking b = bookingService.create(req, roleGuard.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(Map.of("booking", b)));
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(@RequestParam(required = false) String status,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.ok(bookingService.listForUser(roleGuard.currentUserId(), status, page, limit));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> get(@PathVariable String id) {
        Booking b = bookingService.get(id, roleGuard.currentUserId(), roleGuard.currentUser().getRole());
        return ApiResponse.ok(Map.of("booking", b));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<Map<String, Object>> cancel(@PathVariable String id,
                                                   @RequestBody(required = false) CancelBookingRequest req) {
        if (req == null) req = new CancelBookingRequest();
        Booking b = bookingService.cancel(id, req, roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("booking", b));
    }

    @PostMapping("/recurring")
    public ResponseEntity<ApiResponse<Map<String, Object>>> recurring(@RequestBody RecurringBookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(bookingService.createRecurring(req, roleGuard.currentUserId())));
    }
}
