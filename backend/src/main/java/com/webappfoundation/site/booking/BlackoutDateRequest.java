package com.webappfoundation.site.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Admin create/update payload for a blackout date. workflowCode: table | brunch | pickup | blank (all). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlackoutDateRequest {
    private LocalDate date;
    private String workflowCode;
    private String reason;
}
