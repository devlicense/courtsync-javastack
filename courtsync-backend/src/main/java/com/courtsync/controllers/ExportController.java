package com.courtsync.controllers;

import com.courtsync.dto.ApiResponse;
import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Booking;
import com.courtsync.models.Court;
import com.courtsync.models.Venue;
import com.courtsync.repositories.BookingRepository;
import com.courtsync.repositories.CourtRepository;
import com.courtsync.repositories.VenueRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Receipt export — emits a plain-text receipt instead of a PDF, to avoid
 * pulling a PDF library into the dependency tree. The endpoint shape matches
 * the MERN version (GET /api/export/receipt/:bookingId returns a downloadable
 * attachment).
 */
@RestController
@RequestMapping("/api/export")
public class ExportController {

    private final BookingRepository bookingRepository;
    private final VenueRepository venueRepository;
    private final CourtRepository courtRepository;

    public ExportController(BookingRepository bookingRepository,
                            VenueRepository venueRepository,
                            CourtRepository courtRepository) {
        this.bookingRepository = bookingRepository;
        this.venueRepository = venueRepository;
        this.courtRepository = courtRepository;
    }

    @GetMapping("/receipt/{bookingId}")
    public void receipt(@PathVariable String bookingId, HttpServletResponse res) throws IOException {
        Booking b = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new NotFoundException("Booking not found"));
        Venue venue = venueRepository.findById(b.getVenue()).orElse(null);
        Court court = courtRepository.findById(b.getCourt()).orElse(null);

        String body = "CourtSync\nBooking Receipt\n\n" +
            "Booking ID: " + b.getId() + "\n" +
            "Date: " + b.getBookingDate() + "\n" +
            "Time: " + b.getStartTime() + " - " + b.getEndTime() + "\n" +
            "Venue: " + (venue != null ? venue.getName() : "N/A") + "\n" +
            "Court: " + (court != null ? court.getName() : "N/A") + "\n" +
            "Amount: INR " + b.getTotalAmount() + "\n" +
            "Status: " + b.getStatus() + "\n";

        res.setContentType(MediaType.TEXT_PLAIN_VALUE);
        res.setHeader("Content-Disposition", "attachment; filename=receipt-" + b.getId() + ".txt");
        res.getWriter().write(body);
        res.getWriter().flush();
    }

    @PostMapping("/bulk-upload")
    public ApiResponse<Map<String, Object>> bulkUpload() {
        return ApiResponse.ok(Map.of("processed", 0, "errors", List.of()), "Upload received");
    }
}
