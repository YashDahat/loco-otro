package com.webappfoundation.site.orders;

import com.webappfoundation.site.booking.Seating;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * The per-workflow inputs sent with a site order.
 * table:  date, time ("HH:mm" slot), seating, partySize, occasion?, name, phone, notes?
 * brunch: date (a Sunday), name, phone, notes?, ageConfirmed (required for the bar package)
 * pickup: date (defaults to today), time ("HH:mm" pickup slot), name, phone, teamName?, notes?
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SiteOrderDetailsInput {
    private LocalDate date;
    private String time;
    private Seating seating;
    private Integer partySize;
    private String occasion;
    private String name;
    private String phone;
    private String teamName;
    private String notes;
    private Boolean ageConfirmed;
}
