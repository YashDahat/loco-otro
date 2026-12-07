package com.webappfoundation.site.me;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** The customer's next upcoming table / brunch booking or pickup (for "welcome back"). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NextBookingDto {
    private Long orderId;
    private String orderNumber;
    private String workflowCode;
    private String stageCode;
    private LocalDate date;
    private String time;
    private Integer partySize;
    private Integer seats;
}
