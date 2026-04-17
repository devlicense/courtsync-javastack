package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.exceptions.AppException;
import com.courtsync.models.Slot;
import com.courtsync.security.RoleGuard;
import com.courtsync.services.SlotService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/slots")
public class SlotController {

    private final SlotService slotService;
    private final RoleGuard roleGuard;

    public SlotController(SlotService slotService, RoleGuard roleGuard) {
        this.slotService = slotService;
        this.roleGuard = roleGuard;
    }

    @GetMapping("/court/{courtId}")
    public ApiResponse<Map<String, Object>> byCourt(@PathVariable String courtId,
                                                    @RequestParam(required = false) String date) {
        if (date == null) throw new AppException("Date query parameter is required", HttpStatus.BAD_REQUEST);
        List<Slot> slots = slotService.byCourt(courtId, date);
        return ApiResponse.ok(Map.of("slots", slots));
    }

    @GetMapping("/venue/{venueId}")
    public ApiResponse<Map<String, Object>> byVenue(@PathVariable String venueId,
                                                    @RequestParam(required = false) String startDate,
                                                    @RequestParam(required = false) String endDate) {
        if (startDate == null) throw new AppException("startDate is required", HttpStatus.BAD_REQUEST);
        return ApiResponse.ok(Map.of("slots", slotService.byVenue(venueId, startDate, endDate)));
    }

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ApiResponse<Map<String, Object>> generate(@RequestBody Map<String, String> body) {
        String courtId = body.get("courtId");
        String startDate = body.get("startDate");
        String endDate = body.get("endDate");
        return ApiResponse.ok(slotService.generate(courtId, startDate, endDate));
    }

    @PostMapping("/{slotId}/lock")
    public ApiResponse<Map<String, Object>> lock(@PathVariable String slotId) {
        Slot slot = slotService.lock(slotId, roleGuard.currentUserId());
        return ApiResponse.ok(Map.of("slot", slot, "lockExpiresAt", slot.getLockExpiresAt()));
    }
}
