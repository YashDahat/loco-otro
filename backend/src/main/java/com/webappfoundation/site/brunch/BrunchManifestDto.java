package com.webappfoundation.site.brunch;

import com.webappfoundation.site.orders.StaffOrderRowDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/** Staff list of brunch bookings for a Sunday. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BrunchManifestDto {
    private LocalDate date;
    private Integer seatCap;
    private int seatsSold;
    private List<StaffOrderRowDto> bookings;
}
