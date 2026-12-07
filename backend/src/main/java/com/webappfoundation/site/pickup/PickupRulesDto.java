package com.webappfoundation.site.pickup;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/** Public pickup rules for /menu and /lunch. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PickupRulesDto {
    private LocalDate today;
    private int maxDaysAhead;
    private int slotMinutes;
    private int leadMinutes;
    private String lastSlot;
    private List<String> lunchDays;
    private String lunchStart;
    private String lunchEnd;
    private int notesMax;
}
