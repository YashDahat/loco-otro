package com.webappfoundation.site.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A bookable time slot. coversLeft is null for pickup slots. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotDto {
    private String time;
    private boolean available;
    private Integer coversLeft;
}
