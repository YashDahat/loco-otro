package com.webappfoundation.site.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Admin create/update payload for a seating capacity row. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingCapacityRequest {
    private Seating seating;
    private Integer capacityCovers;
    private Integer slotMinutes;
    private Integer dayOfWeek;
    private Boolean active;
}
