package com.webappfoundation.site.brunch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Admin create/update payload for a brunch Sunday. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BrunchDateRequest {
    private LocalDate date;
    private Integer seatCap;
    private String menuNote;
    private Boolean active;
}
