package com.webappfoundation.site.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Covers booked in one slot + seating on the staff day sheet. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotCoversDto {
    private String time;
    private Seating seating;
    private int covers;
    private int bookings;
    private Integer capacity;
}
