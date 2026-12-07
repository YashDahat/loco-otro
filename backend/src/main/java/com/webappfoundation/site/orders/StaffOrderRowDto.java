package com.webappfoundation.site.orders;

import com.webappfoundation.model.PaymentState;
import com.webappfoundation.site.booking.Seating;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One booking / pickup row on a staff day sheet (orders + their details). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffOrderRowDto {
    private Long orderId;
    private String orderNumber;
    private String workflowCode;
    private String stageCode;
    private PaymentState paymentState;
    private BigDecimal total;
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
    private String itemsSummary;

    public static StaffOrderRowDto from(SiteBookingLedger.Entry e) {
        SiteOrderDetail d = e.detail();
        StringBuilder items = new StringBuilder();
        e.order().getItems().forEach(i -> {
            if (items.length() > 0) {
                items.append(", ");
            }
            items.append(i.getQuantity()).append(" x ").append(i.getName());
        });
        return StaffOrderRowDto.builder()
                .orderId(e.order().getId()).orderNumber(e.order().getOrderNumber())
                .workflowCode(d.getWorkflowCode()).stageCode(e.order().getCurrentStageCode())
                .paymentState(e.order().getPaymentState()).total(e.order().getTotal())
                .date(d.getBookingDate()).time(d.getSlotTime()).seating(d.getSeating())
                .partySize(d.getPartySize()).seats(d.getSeats()).occasion(d.getOccasion())
                .name(d.getGuestName()).phone(d.getPhone()).teamName(d.getTeamName()).notes(d.getNotes())
                .itemsSummary(items.toString())
                .build();
    }
}
