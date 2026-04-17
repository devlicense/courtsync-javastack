package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Court;
import com.courtsync.models.User;
import com.courtsync.models.Venue;
import com.courtsync.repositories.CourtRepository;
import com.courtsync.repositories.UserRepository;
import com.courtsync.repositories.VenueRepository;
import com.courtsync.security.RoleGuard;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/onboarding")
public class OnboardingController {

    private final VenueRepository venueRepository;
    private final CourtRepository courtRepository;
    private final UserRepository userRepository;
    private final RoleGuard roleGuard;

    public OnboardingController(VenueRepository venueRepository,
                                CourtRepository courtRepository,
                                UserRepository userRepository,
                                RoleGuard roleGuard) {
        this.venueRepository = venueRepository;
        this.courtRepository = courtRepository;
        this.userRepository = userRepository;
        this.roleGuard = roleGuard;
    }

    @PostMapping("/venue")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createVenue(@RequestBody Venue venue) {
        venue.setOwner(roleGuard.currentUserId());
        Venue saved = venueRepository.save(venue);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(Map.of("venue", saved)));
    }

    @PostMapping("/courts")
    public ResponseEntity<ApiResponse<Map<String, Object>>> addCourts(@RequestBody Map<String, Object> body) {
        String venueId = (String) body.get("venueId");
        venueRepository.findById(venueId).orElseThrow(() -> new NotFoundException("Venue not found"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> courts = (List<Map<String, Object>>) body.get("courts");
        List<Court> created = courts.stream()
            .map(c -> Court.builder()
                .venue(venueId)
                .name((String) c.get("name"))
                .type((String) c.getOrDefault("type", "doubles"))
                .surface((String) c.getOrDefault("surface", "synthetic"))
                .isActive(true)
                .build())
            .toList();
        List<Court> saved = courtRepository.saveAll(created);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(Map.of("courts", saved)));
    }

    @PostMapping("/complete")
    public ApiResponse<Map<String, Object>> complete() {
        User u = userRepository.findById(roleGuard.currentUserId())
            .orElseThrow(() -> new NotFoundException("User not found"));
        u.setOnboardingComplete(true);
        u.setRole("owner");
        return ApiResponse.ok(Map.of("user", userRepository.save(u)));
    }
}
