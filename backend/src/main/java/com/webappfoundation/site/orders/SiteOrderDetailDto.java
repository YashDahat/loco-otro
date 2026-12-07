package com.webappfoundation.site.orders;

import com.webappfoundation.site.booking.Seating;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

/** Read shape of the stored order details (customer sees only their own). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SiteOrderDetailDto {
    private Long orderId;
    private String workflowCode;
    private LocalDate date;
    private String time;
    private Seating seating;
    private Integer partySize;
    private Integer seats;
    private String occasion;
    private String name;
    private String phone;
    private String teamName;
    private String notes;
    private boolean ageConfirmed;
    private Instant createdAt;

    public static SiteOrderDetailDto from(SiteOrderDetail d) {
        if (d == null) {
            return null;
        }
        return SiteOrderDetailDto.builder()
                .orderId(d.getOrderId()).workflowCode(d.getWorkflowCode()).date(d.getBookingDate())
                .time(d.getSlotTime()).seating(d.getSeating()).partySize(d.getPartySize()).seats(d.getSeats())
                .occasion(d.getOccasion()).name(d.getGuestName()).phone(d.getPhone()).teamName(d.getTeamName())
                .notes(d.getNotes()).ageConfirmed(d.isAgeConfirmed()).createdAt(d.getCreatedAt())
                .build();
    }
}
