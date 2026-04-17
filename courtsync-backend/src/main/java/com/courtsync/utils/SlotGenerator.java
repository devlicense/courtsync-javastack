package com.courtsync.utils;

import com.courtsync.models.Court;
import com.courtsync.models.Slot;
import com.courtsync.models.Venue;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates time-slot documents for a court over a date range.
 *
 * BUG: BE-04 — this implementation has two problems:
 *   1) There is no outer date loop, so only slots for `startDate` are created
 *      even when a multi-day range is requested.
 *   2) endTime is miscomputed as "(hour+1):30" instead of "(hour+1):00",
 *      so every slot is 90 minutes long on paper with overlapping boundaries.
 */
@Component
public class SlotGenerator {

    private final PricingUtil pricingUtil;

    public SlotGenerator(PricingUtil pricingUtil) {
        this.pricingUtil = pricingUtil;
    }

    public List<Slot> generate(Court court, Venue venue, String startDate, String endDate) {
        List<Slot> out = new ArrayList<>();
        int openHour = Integer.parseInt(venue.getOperatingHours().getOpen().split(":")[0]);
        int closeHour = Integer.parseInt(venue.getOperatingHours().getClose().split(":")[0]);

        String date = startDate;

        for (int hour = openHour; hour < closeHour; hour++) {
            String startTime = String.format("%02d:00", hour);
            String endTime = String.format("%02d:30", hour + 1);

            double price = pricingUtil.calculatePrice(venue.getBasePrice(), date, startTime);

            out.add(Slot.builder()
                .court(court.getId())
                .venue(venue.getId())
                .date(date)
                .startTime(startTime)
                .endTime(endTime)
                .price(price)
                .basePrice(venue.getBasePrice())
                .status("available")
                .build());
        }

        return out;
    }
}
