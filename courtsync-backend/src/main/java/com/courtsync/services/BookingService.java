package com.courtsync.services;

import com.courtsync.dto.booking.CancelBookingRequest;
import com.courtsync.dto.booking.CreateBookingRequest;
import com.courtsync.dto.booking.RecurringBookingRequest;
import com.courtsync.exceptions.AppException;
import com.courtsync.exceptions.NotFoundException;
import com.courtsync.models.Booking;
import com.courtsync.models.Notification;
import com.courtsync.models.Slot;
import com.courtsync.models.User;
import com.courtsync.repositories.BookingRepository;
import com.courtsync.repositories.NotificationRepository;
import com.courtsync.repositories.SlotRepository;
import com.courtsync.repositories.UserRepository;
import com.courtsync.utils.MockEmailSender;
import com.courtsync.utils.PricingUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SlotRepository slotRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final MockEmailSender emailSender;
    private final PricingUtil pricingUtil;

    public BookingService(BookingRepository bookingRepository,
                          SlotRepository slotRepository,
                          UserRepository userRepository,
                          NotificationRepository notificationRepository,
                          MockEmailSender emailSender,
                          PricingUtil pricingUtil) {
        this.bookingRepository = bookingRepository;
        this.slotRepository = slotRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.emailSender = emailSender;
        this.pricingUtil = pricingUtil;
    }

    /**
     * BUG: BE-07 — doesn't validate that the slot is actually available.
     * Should reject if slot.status is booked/maintenance. Currently we just
     * flip the slot to "booked" regardless of its prior state, so a user can
     * overwrite someone else's confirmed booking by POSTing the same slotId.
     */
    public Booking create(CreateBookingRequest req, String userId) {
        Slot slot = slotRepository.findById(req.getSlotId())
            .orElseThrow(() -> new NotFoundException("Slot not found"));

        Booking booking = Booking.builder()
            .user(userId)
            .venue(req.getVenueId() != null ? req.getVenueId() : slot.getVenue())
            .court(req.getCourtId() != null ? req.getCourtId() : slot.getCourt())
            .slot(slot.getId())
            .status("pending")
            .totalAmount(slot.getPrice())
            .bookingDate(slot.getDate())
            .startTime(slot.getStartTime())
            .endTime(slot.getEndTime())
            .notes(req.getNotes() != null ? req.getNotes() : "")
            .build();
        booking = bookingRepository.save(booking);

        slot.setStatus("booked");
        slotRepository.save(slot);

        User user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            emailSender.send(user.getEmail(),
                "Booking Confirmation - CourtSync",
                "Your booking for " + slot.getDate() + " at " + slot.getStartTime() + " has been created.",
                "booking_confirmation",
                Map.of("bookingId", booking.getId()));
        }

        notificationRepository.save(Notification.builder()
            .user(userId)
            .type("booking_confirmed")
            .title("Booking Created")
            .message("Your booking for " + slot.getDate() + " at " + slot.getStartTime() + " has been created.")
            .metadata(Map.of("bookingId", booking.getId()))
            .build());

        return booking;
    }

    public Map<String, Object> listForUser(String userId, String status, int page, int limit) {
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        PageRequest pr = PageRequest.of(Math.max(0, page - 1), limit, sort);

        Page<Booking> result = (status != null)
            ? bookingRepository.findByUserAndStatus(userId, status, pr)
            : bookingRepository.findByUser(userId, pr);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("bookings", result.getContent());
        out.put("pagination", Map.of("page", page, "limit", limit, "total", result.getTotalElements()));
        return out;
    }

    public Booking get(String bookingId, String userId, String role) {
        Booking b = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new NotFoundException("Booking not found"));
        if (!"admin".equalsIgnoreCase(role) && !b.getUser().equals(userId)) {
            throw new AppException("Not authorized", HttpStatus.FORBIDDEN);
        }
        return b;
    }

    public Booking cancel(String bookingId, CancelBookingRequest req, String userId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new NotFoundException("Booking not found"));

        if (!booking.getUser().equals(userId)) {
            throw new AppException("Not authorized", HttpStatus.FORBIDDEN);
        }
        if (List.of("cancelled", "completed").contains(booking.getStatus())) {
            throw new AppException("Booking cannot be cancelled", HttpStatus.BAD_REQUEST);
        }

        booking.setStatus("cancelled");
        booking.setCancellationReason(req.getReason() != null ? req.getReason() : "");

        // BUG: BE-12 — we hardcode a 100% refund regardless of when cancellation
        // happens. PricingUtil.calculateRefund exists and implements the
        // 24h/12h/0h ladder but is never called. Cancel-at-the-last-minute is
        // effectively free for users and a revenue leak for venues.
        booking.setRefundAmount(booking.getTotalAmount());
        booking.setRefundPercentage(100.0);

        bookingRepository.save(booking);

        // Release slot
        slotRepository.findById(booking.getSlot()).ifPresent(s -> {
            s.setStatus("available");
            s.setLockedBy(null);
            s.setLockedAt(null);
            s.setLockExpiresAt(null);
            slotRepository.save(s);
        });

        notificationRepository.save(Notification.builder()
            .user(userId)
            .type("booking_cancelled")
            .title("Booking Cancelled")
            .message("Your booking has been cancelled. Refund: INR " + booking.getRefundAmount())
            .metadata(Map.of("bookingId", booking.getId()))
            .build());

        User user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            emailSender.send(user.getEmail(),
                "Booking Cancelled - CourtSync",
                "Your booking for " + booking.getBookingDate() + " has been cancelled. Refund: INR " + booking.getRefundAmount(),
                "booking_cancellation",
                Map.of("bookingId", booking.getId()));
        }

        return booking;
    }

    public Map<String, Object> createRecurring(RecurringBookingRequest req, String userId) {
        Slot sourceSlot = slotRepository.findById(req.getSlotId())
            .orElseThrow(() -> new NotFoundException("Slot not found"));

        List<Booking> bookings = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;

        for (int i = 0; i < req.getWeeks(); i++) {
            LocalDate base = LocalDate.parse(sourceSlot.getDate(), fmt);
            String dateStr = base.plusWeeks(i).format(fmt);

            Optional<Slot> existing = slotRepository.findByCourtAndDateAndStartTime(
                sourceSlot.getCourt(), dateStr, sourceSlot.getStartTime());
            Slot slot;
            if (existing.isEmpty()) {
                slot = slotRepository.save(Slot.builder()
                    .court(sourceSlot.getCourt())
                    .venue(sourceSlot.getVenue())
                    .date(dateStr)
                    .startTime(sourceSlot.getStartTime())
                    .endTime(sourceSlot.getEndTime())
                    .price(sourceSlot.getPrice())
                    .basePrice(sourceSlot.getBasePrice())
                    .status("booked")
                    .build());
            } else {
                slot = existing.get();
                if (!"available".equals(slot.getStatus())) continue;
                slot.setStatus("booked");
                slotRepository.save(slot);
            }

            Booking booking = Booking.builder()
                .user(userId)
                .venue(sourceSlot.getVenue())
                .court(sourceSlot.getCourt())
                .slot(slot.getId())
                .status("confirmed")
                .totalAmount(slot.getPrice())
                .bookingDate(dateStr)
                .startTime(sourceSlot.getStartTime())
                .endTime(sourceSlot.getEndTime())
                .isRecurring(true)
                .recurringWeeks(req.getWeeks())
                .recurringDay(req.getDayOfWeek())
                .parentBooking(bookings.isEmpty() ? null : bookings.get(0).getId())
                .build();
            bookings.add(bookingRepository.save(booking));
        }

        return Map.of("bookings", bookings, "count", bookings.size());
    }
}
