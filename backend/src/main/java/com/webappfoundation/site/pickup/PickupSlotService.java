package com.webappfoundation.site.pickup;

import com.webappfoundation.site.booking.BlackoutService;
import com.webappfoundation.site.booking.SlotDto;
import com.webappfoundation.site.common.SiteHours;
import com.webappfoundation.site.common.SiteValidation;
import com.webappfoundation.site.orders.SiteBookingLedger;
import com.webappfoundation.site.orders.StaffOrderRowDto;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pickup times: 15-minute slots from opening (or now + 30 min) to 23:15, today to +7 days, minus blackouts.
 * Lunch sets only in the lunch window (Mon and Wed to Fri 12:00 to 15:30).
 */
@Service
public class PickupSlotService {

    public static final String WORKFLOW = "pickup";

    private final BlackoutService blackoutService;
    private final SiteBookingLedger ledger;

    public PickupSlotService(BlackoutService blackoutService, SiteBookingLedger ledger) {
        this.blackoutService = blackoutService;
        this.ledger = ledger;
    }

    public PickupRulesDto rules() {
        return PickupRulesDto.builder()
                .today(SiteHours.today())
                .maxDaysAhead(SiteHours.PICKUP_MAX_DAYS_AHEAD)
                .slotMinutes(SiteHours.PICKUP_SLOT_MINUTES)
                .leadMinutes(SiteHours.PICKUP_LEAD_MINUTES)
                .lastSlot(SiteHours.format(SiteHours.PICKUP_LAST_SLOT))
                .lunchDays(List.of("MONDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"))
                .lunchStart(SiteHours.format(SiteHours.LUNCH_START))
                .lunchEnd(SiteHours.format(SiteHours.LUNCH_END))
                .notesMax(300)
                .build();
    }

    private boolean dateOpen(LocalDate date) {
        LocalDate today = SiteHours.today();
        return date != null && !date.isBefore(today)
                && !date.isAfter(today.plusDays(SiteHours.PICKUP_MAX_DAYS_AHEAD))
                && !blackoutService.isBlackout(WORKFLOW, date);
    }

    public List<SlotDto> slots(LocalDate date, boolean lunch) {
        LocalDate d = date == null ? SiteHours.today() : date;
        if (!dateOpen(d)) {
            return List.of();
        }
        List<SlotDto> out = new ArrayList<>();
        for (LocalTime t : SiteHours.pickupSlots(d, lunch)) {
            out.add(SlotDto.builder().time(SiteHours.format(t)).available(true).build());
        }
        return out;
    }

    public void assertPickup(LocalDate date, String time, boolean lunch) {
        if (!dateOpen(date)) {
            throw SiteValidation.bad("Pickup is available today and up to " + SiteHours.PICKUP_MAX_DAYS_AHEAD
                    + " days ahead — pick another day");
        }
        LocalTime t = SiteHours.parseTime(time);
        if (t == null) {
            throw SiteValidation.bad("Pick a pickup time");
        }
        if (lunch && !SiteHours.inLunchWindow(date, t)) {
            throw SiteValidation.bad("Lunch sets are for pickup Mon and Wed–Fri, 12:00–15:30");
        }
        if (!SiteHours.pickupSlots(date, lunch).contains(t)) {
            throw SiteValidation.bad("Pick one of the available pickup times (at least 30 minutes from now, within opening hours)");
        }
    }

    public List<StaffOrderRowDto> queue(LocalDate date) {
        LocalDate d = date == null ? SiteHours.today() : date;
        List<StaffOrderRowDto> rows = new ArrayList<>();
        for (SiteBookingLedger.Entry e : ledger.live(WORKFLOW, d)) {
            rows.add(StaffOrderRowDto.from(e));
        }
        rows.sort(Comparator.comparing(r -> r.getTime() == null ? "" : r.getTime()));
        return rows;
    }
}
