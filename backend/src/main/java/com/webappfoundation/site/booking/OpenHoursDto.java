package com.webappfoundation.site.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Opening hours for one weekday (closes "24:00" = midnight). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenHoursDto {
    private String day;
    private String opens;
    private String closes;
}
