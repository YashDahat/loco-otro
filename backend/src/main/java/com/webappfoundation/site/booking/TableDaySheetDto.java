package com.webappfoundation.site.booking;

import com.webappfoundation.site.orders.StaffOrderRowDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/** Staff view of a day's table bookings: covers by slot and the booking list. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TableDaySheetDto {
    private LocalDate date;
    private int totalCovers;
    private int totalBookings;
    private List<SlotCoversDto> bySlot;
    private List<StaffOrderRowDto> bookings;
}
