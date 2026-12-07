package com.webappfoundation.site.common;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Loco Otro's opening hours and slot grids (Asia/Kolkata). Google hours: Monday and Wednesday to Sunday
 * 8 am to 12 am; Tuesday 12 pm to 12 am. Table slots every 30 min up to 22:30; pickup slots every 15 min
 * up to 23:15; office lunch window Mon and Wed to Fri 12:00 to 15:30.
 */
public final class SiteHours {

    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    public static final int TABLE_SLOT_MINUTES = 30;
    public static final int PICKUP_SLOT_MINUTES = 15;
    public static final int TABLE_LEAD_MINUTES = 15;
    public static final int PICKUP_LEAD_MINUTES = 30;
    public static final LocalTime TABLE_LAST_SLOT = LocalTime.of(22, 30);
    public static final LocalTime PICKUP_LAST_SLOT = LocalTime.of(23, 15);
    public static final LocalTime LUNCH_START = LocalTime.of(12, 0);
    public static final LocalTime LUNCH_END = LocalTime.of(15, 30);
    public static final int TABLE_MAX_DAYS_AHEAD = 30;
    public static final int PICKUP_MAX_DAYS_AHEAD = 7;
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");

    private SiteHours() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }

    public static LocalTime opensAt(DayOfWeek day) {
        return day == DayOfWeek.TUESDAY ? LocalTime.of(12, 0) : LocalTime.of(8, 0);
    }

    public static boolean isLunchDay(DayOfWeek day) {
        return day == DayOfWeek.MONDAY || day == DayOfWeek.WEDNESDAY
                || day == DayOfWeek.THURSDAY || day == DayOfWeek.FRIDAY;
    }

    public static boolean inLunchWindow(LocalDate date, LocalTime time) {
        return isLunchDay(date.getDayOfWeek()) && !time.isBefore(LUNCH_START) && !time.isAfter(LUNCH_END);
    }

    /** 30-minute table slots from opening to 22:30; for today only slots at least 15 minutes ahead. */
    public static List<LocalTime> tableSlots(LocalDate date) {
        return slots(date, opensAt(date.getDayOfWeek()), TABLE_LAST_SLOT, TABLE_SLOT_MINUTES, TABLE_LEAD_MINUTES);
    }

    /** 15-minute pickup slots from opening (or now + 30 min) to 23:15; lunchOnly keeps the lunch window. */
    public static List<LocalTime> pickupSlots(LocalDate date, boolean lunchOnly) {
        List<LocalTime> all = slots(date, opensAt(date.getDayOfWeek()), PICKUP_LAST_SLOT, PICKUP_SLOT_MINUTES,
                PICKUP_LEAD_MINUTES);
        if (!lunchOnly) {
            return all;
        }
        List<LocalTime> lunch = new ArrayList<>();
        for (LocalTime t : all) {
            if (inLunchWindow(date, t)) {
                lunch.add(t);
            }
        }
        return lunch;
    }

    private static List<LocalTime> slots(LocalDate date, LocalTime first, LocalTime last, int step, int leadMinutes) {
        List<LocalTime> out = new ArrayList<>();
        LocalDateTime earliest = now().plusMinutes(leadMinutes);
        LocalDateTime t = date.atTime(first);
        LocalDateTime end = date.atTime(last);
        while (!t.isAfter(end)) {
            if (!t.isBefore(earliest)) {
                out.add(t.toLocalTime());
            }
            t = t.plusMinutes(step);
        }
        return out;
    }

    public static LocalTime parseTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(raw.trim(), HHMM);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static String format(LocalTime time) {
        return time == null ? null : time.format(HHMM);
    }
}
