package com.webappfoundation.site.me;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** "Get started" checklist + a couple of welcome-back pointers for the signed-in customer. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GettingStartedDto {
    private boolean triedTable;
    private boolean triedBrunch;
    private boolean triedPickup;
    private boolean leftFeedback;
    private boolean reviewedItem;
    private boolean madeSuggestion;
    private boolean addedFavourite;
    private int completed;
    private int total;
    private NextBookingDto nextBooking;
    private Long lastPickupOrderId;
}
