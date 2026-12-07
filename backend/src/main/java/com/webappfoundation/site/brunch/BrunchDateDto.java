package com.webappfoundation.site.brunch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A brunch Sunday with live seat counts. bookingClosesAt (IST) = Saturday 18:00 before, when tables are set. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BrunchDateDto {
    private Long id;
    private LocalDate date;
    private int seatCap;
    private int seatsSold;
    private int seatsLeft;
    private boolean soldOut;
    private boolean bookingOpen;
    private LocalDateTime bookingClosesAt;
    private String menuNote;
    private boolean active;
}
