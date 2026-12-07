package com.webappfoundation.site.booking;

import com.webappfoundation.site.common.SiteHours;
import com.webappfoundation.site.common.SiteValidation;
import com.webappfoundation.site.orders.SiteBookingLedger;
import com.webappfoundation.site.orders.StaffOrderRowDto;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Table availability: 30-minute slots within opening hours (Tuesday from 12:00, last slot 22:30), today to
 * +30 days, minus blackouts. A slot is full for a seating when booked covers + partySize exceed that seating's
 * capacity. Covers are summed from live (not cancelled / no-show) table orders.
 */
@Service
public class TableAvailabilityService {

    public static final String WORKFLOW = "table";
    public static final int STANDARD_MIN = 1;
    public static final int STANDARD_MAX = 8;
    public static final int GROUP_MIN = 9;
    public static final int GROUP_MAX = 30;
    public static final List<String> OCCASIONS = List.of("none", "birthday", "anniversary", "client meeting", "other");

    private final BookingCapacityService capacityService;
    private final BlackoutService blackoutService;
    private final SiteBookingLedger ledger;

    public TableAvailabilityService(BookingCapacityService capacityService, BlackoutService blackoutService,
                                    SiteBookingLedger ledger) {
        this.capacityService = capacityService;
        this.blackoutService = blackoutService;
        this.ledger = ledger;
    }

    public BookingRulesDto rules() {
        List<OpenHoursDto> hours = new ArrayList<>();
        for (DayOfWeek d : DayOfWeek.values()) {
            hours.add(OpenHoursDto.builder().day(d.name())
                    .opens(SiteHours.format(SiteHours.opensAt(d))).closes("24:00").build());
        }
        LocalDate today = SiteHours.today();
        return BookingRulesDto.builder()
                .today(today)
                .maxDaysAhead(SiteHours.TABLE_MAX_DAYS_AHEAD)
                .slotMinutes(SiteHours.TABLE_SLOT_MINUTES)
                .lastSlot(SiteHours.format(SiteHours.TABLE_LAST_SLOT))
                .standardPartyMin(STANDARD_MIN).standardPartyMax(STANDARD_MAX)
                .groupPartyMin(GROUP_MIN).groupPartyMax(GROUP_MAX)
                .notesMax(300)
                .occasions(OCCASIONS)
                .seatings(capacityService.activeSeatings())
                .openHours(hours)
                .blackoutDates(blackoutService.upcoming(WORKFLOW, today))
                .build();
    }

    public boolean dateBookable(LocalDate date) {
        LocalDate today = SiteHours.today();
        return date != null && !date.isBefore(today)
                && !date.isAfter(today.plusDays(SiteHours.TABLE_MAX_DAYS_AHEAD))
                && !blackoutService.isBlackout(WORKFLOW, date);
    }

    public List<SlotDto> slots(LocalDate date, Seating seating, int partySize) {
        if (!dateBookable(date) || seating == null) {
            return List.of();
        }
        Integer cap = capacityService.capacityFor(seating, date.getDayOfWeek());
        if (cap == null) {
            return List.of();
        }
        Map<String, Integer> booked = coversBySlot(date, seating);
        int party = Math.max(1, partySize);
        List<SlotDto> out = new ArrayList<>();
        for (LocalTime t : SiteHours.tableSlots(date)) {
            String key = SiteHours.format(t);
            int left = Math.max(0, cap - booked.getOrDefault(key, 0));
            out.add(SlotDto.builder().time(key).available(left >= party).coversLeft(left).build());
        }
        return out;
    }

    /** Throws 400 for an invalid date/slot and 409 when the slot no longer has room. */
    public void assertBookable(LocalDate date, String time, Seating seating, int partySize) {
        if (date == null) {
            throw SiteValidation.bad("Pick a date");
        }
        if (!dateBookable(date)) {
            throw SiteValidation.bad("We can't take bookings for that date — pick a day within the next "
                    + SiteHours.TABLE_MAX_DAYS_AHEAD + " days");
        }
        if (seating == null) {
            throw SiteValidation.bad("Pick indoor, outdoor or bar seating");
        }
        LocalTime t = SiteHours.parseTime(time);
        if (t == null || !SiteHours.tableSlots(date).contains(t)) {
            throw SiteValidation.bad("Pick one of the available time slots");
        }
        Integer cap = capacityService.capacityFor(seating, date.getDayOfWeek());
        if (cap == null) {
            throw SiteValidation.conflict("That seating isn't taking bookings — try another");
        }
        int booked = coversBySlot(date, seating).getOrDefault(SiteHours.format(t), 0);
        if (booked + partySize > cap) {
            throw SiteValidation.conflict("That slot just filled up — please pick another time");
        }
    }

    private Map<String, Integer> coversBySlot(LocalDate date, Seating seating) {
        Map<String, Integer> out = new HashMap<>();
        for (SiteBookingLedger.Entry e : ledger.live(WORKFLOW, date)) {
            if (e.detail().getSeating() != seating || e.detail().getSlotTime() == null) {
                continue;
            }
            int party = e.detail().getPartySize() == null ? 0 : e.detail().getPartySize();
            out.merge(e.detail().getSlotTime(), party, Integer::sum);
        }
        return out;
    }

    /** Staff day sheet: live bookings for the date, covers per slot + seating. */
    public TableDaySheetDto daySheet(LocalDate date) {
        LocalDate d = date == null ? SiteHours.today() : date;
        List<SiteBookingLedger.Entry> live = ledger.live(WORKFLOW, d);
        Map<String, SlotCoversDto> bySlot = new LinkedHashMap<>();
        int total = 0;
        List<StaffOrderRowDto> rows = new ArrayList<>();
        for (SiteBookingLedger.Entry e : live) {
            int party = e.detail().getPartySize() == null ? 0 : e.detail().getPartySize();
            total += party;
            String key = e.detail().getSlotTime() + "|" + e.detail().getSeating();
            SlotCoversDto sc = bySlot.computeIfAbsent(key, k -> SlotCoversDto.builder()
                    .time(e.detail().getSlotTime()).seating(e.detail().getSeating())
                    .capacity(e.detail().getSeating() == null ? null
                            : capacityService.capacityFor(e.detail().getSeating(), d.getDayOfWeek()))
                    .build());
            sc.setCovers(sc.getCovers() + party);
            sc.setBookings(sc.getBookings() + 1);
            rows.add(StaffOrderRowDto.from(e));
        }
        rows.sort(Comparator.comparing(r -> r.getTime() == null ? "" : r.getTime()));
        List<SlotCoversDto> slots = new ArrayList<>(bySlot.values());
        slots.sort(Comparator.comparing((SlotCoversDto s) -> s.getTime() == null ? "" : s.getTime())
                .thenComparing(s -> s.getSeating() == null ? "" : s.getSeating().name()));
        return TableDaySheetDto.builder().date(d).totalCovers(total).totalBookings(rows.size())
                .bySlot(slots).bookings(rows).build();
    }
}
