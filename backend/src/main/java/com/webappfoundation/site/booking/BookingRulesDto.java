package com.webappfoundation.site.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/** Public rules the /book form validates against. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingRulesDto {
    private LocalDate today;
    private int maxDaysAhead;
    private int slotMinutes;
    private String lastSlot;
    private int standardPartyMin;
    private int standardPartyMax;
    private int groupPartyMin;
    private int groupPartyMax;
    private int notesMax;
    private List<String> occasions;
    private List<Seating> seatings;
    private List<OpenHoursDto> openHours;
    private List<BlackoutDate> blackoutDates;
}
