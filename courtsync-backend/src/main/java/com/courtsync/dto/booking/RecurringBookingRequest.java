package com.courtsync.dto.booking;

import lombok.Data;

@Data
public class RecurringBookingRequest {
    private String slotId;
    private Integer weeks;
    private Integer dayOfWeek;
}
