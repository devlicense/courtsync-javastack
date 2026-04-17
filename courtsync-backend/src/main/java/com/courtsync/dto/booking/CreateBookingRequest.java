package com.courtsync.dto.booking;

import lombok.Data;

@Data
public class CreateBookingRequest {
    private String slotId;
    private String venueId;
    private String courtId;
    private String notes;
}
