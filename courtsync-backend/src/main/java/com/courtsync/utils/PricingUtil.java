package com.courtsync.utils;

import com.courtsync.repositories.HolidayRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/**
 * Dynamic pricing and refund calculation.
 *
 * Expected pricing ladder:
 *   Peak hours (17:00-21:00 weekdays): 1.5x
 *   Weekend (Sat/Sun): 1.5x
 *   Peak + Weekend: 2.0x
 *   Holiday: use holiday multiplier (default 2.5x)
 */
@Component
public class PricingUtil {

    private final HolidayRepository holidayRepository;

    public PricingUtil(HolidayRepository holidayRepository) {
        this.holidayRepository = holidayRepository;
    }

    // BUG: BE-18 — returns base price unchanged. Peak/weekend/holiday multipliers
    // are never applied, so all slots cost the venue's basePrice regardless of
    // when they are. The ladder above is the spec that should be honoured.
    public double calculatePrice(double basePrice, String date, String startTime) {
        return basePrice;
    }

    public record Refund(double refundAmount, double refundPercentage) {}

    public Refund calculateRefund(double totalAmount, String bookingDate, String startTime) {
        LocalDate d = LocalDate.parse(bookingDate);
        LocalTime t = LocalTime.parse(startTime);
        LocalDateTime bookingAt = LocalDateTime.of(d, t);

        long hoursUntil = ChronoUnit.HOURS.between(LocalDateTime.now(), bookingAt);

        if (hoursUntil > 24) return new Refund(totalAmount, 100.0);
        if (hoursUntil > 12) return new Refund(totalAmount * 0.5, 50.0);
        return new Refund(0.0, 0.0);
    }
}
