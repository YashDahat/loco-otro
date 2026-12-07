package com.webappfoundation.site.brunch;

import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.service.AuditActions;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.SpreadsheetParser;
import com.webappfoundation.site.booking.BlackoutService;
import com.webappfoundation.site.common.SiteHours;
import com.webappfoundation.site.common.SiteValidation;
import com.webappfoundation.site.orders.SiteBookingLedger;
import com.webappfoundation.site.orders.StaffOrderRowDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sunday Brunch dates and seats. Seats sold = quantities on live brunch orders for that Sunday (unpaid holds
 * count until the foundation sweep cancels them). Booking closes Saturday 18:00 IST, when tables are set and
 * free cancellation ends.
 */
@Service
public class BrunchService {

    public static final String WORKFLOW = "brunch";
    public static final int PUBLIC_DATES = 6;
    public static final int MAX_SEATS_PER_BOOKING = 12;

    private final BrunchDateRepository repository;
    private final BlackoutService blackoutService;
    private final SiteBookingLedger ledger;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public BrunchService(BrunchDateRepository repository, BlackoutService blackoutService, SiteBookingLedger ledger,
                         SpreadsheetParser spreadsheetParser, AuditService auditService) {
        this.repository = repository;
        this.blackoutService = blackoutService;
        this.ledger = ledger;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    public static LocalDateTime bookingClosesAt(LocalDate sunday) {
        return sunday.minusDays(1).atTime(LocalTime.of(18, 0));
    }

    public int seatsSold(LocalDate date) {
        int sold = 0;
        for (SiteBookingLedger.Entry e : ledger.live(WORKFLOW, date)) {
            sold += e.detail().getSeats() == null ? 0 : e.detail().getSeats();
        }
        return sold;
    }

    /** The next bookable Sundays (active, not blacked out, booking still open), at most 6. */
    public List<BrunchDateDto> publicDates() {
        LocalDateTime now = SiteHours.now();
        List<BrunchDateDto> out = new ArrayList<>();
        for (BrunchDate b : repository.findByBrunchDateGreaterThanEqualAndActiveTrueOrderByBrunchDateAsc(SiteHours.today())) {
            if (out.size() >= PUBLIC_DATES) {
                break;
            }
            if (b.getBrunchDate().getDayOfWeek() != DayOfWeek.SUNDAY
                    || blackoutService.isBlackout(WORKFLOW, b.getBrunchDate())
                    || !now.isBefore(bookingClosesAt(b.getBrunchDate()))) {
                continue;
            }
            out.add(toDto(b));
        }
        return out;
    }

    /** Throws 400 for a date that isn't open for booking and 409 when seats ran out. */
    public void assertBookable(LocalDate date, int seats) {
        if (date == null) {
            throw SiteValidation.bad("Pick a Sunday");
        }
        if (date.getDayOfWeek() != DayOfWeek.SUNDAY) {
            throw SiteValidation.bad("Brunch is on Sundays only");
        }
        BrunchDate b = repository.findByBrunchDate(date).orElse(null);
        if (b == null || !b.isActive() || blackoutService.isBlackout(WORKFLOW, date)) {
            throw SiteValidation.bad("We aren't taking brunch bookings for that Sunday");
        }
        if (!SiteHours.now().isBefore(bookingClosesAt(date))) {
            throw SiteValidation.bad("Bookings for that Sunday closed on Saturday at 6 pm");
        }
        if (seats < 1 || seats > MAX_SEATS_PER_BOOKING) {
            throw SiteValidation.bad("Book between 1 and " + MAX_SEATS_PER_BOOKING + " seats");
        }
        int left = b.getSeatCap() - seatsSold(date);
        if (seats > left) {
            throw SiteValidation.conflict(left <= 0 ? "That Sunday just sold out — try the next one"
                    : "Only " + left + " seat" + (left == 1 ? "" : "s") + " left for that Sunday");
        }
    }

    public BrunchManifestDto manifest(LocalDate date) {
        LocalDate d = date;
        if (d == null) {
            LocalDate today = SiteHours.today();
            d = today.plusDays((7 - today.getDayOfWeek().getValue()) % 7);
        }
        List<StaffOrderRowDto> rows = new ArrayList<>();
        int sold = 0;
        for (SiteBookingLedger.Entry e : ledger.live(WORKFLOW, d)) {
            rows.add(StaffOrderRowDto.from(e));
            sold += e.detail().getSeats() == null ? 0 : e.detail().getSeats();
        }
        Integer cap = repository.findByBrunchDate(d).map(BrunchDate::getSeatCap).orElse(null);
        return BrunchManifestDto.builder().date(d).seatCap(cap).seatsSold(sold).bookings(rows).build();
    }

    // ── Admin ──

    public List<BrunchDateDto> adminList() {
        return repository.findAllByOrderByBrunchDateAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public BrunchDateDto create(BrunchDateRequest req) {
        validate(req);
        if (repository.existsByBrunchDate(req.getDate())) {
            throw SiteValidation.conflict("That Sunday is already listed");
        }
        BrunchDate saved = repository.save(apply(new BrunchDate(), req));
        auditService.record("SITE_BRUNCH_DATE_CREATED", AuditActions.SUCCESS, "SITE_BRUNCH_DATE",
                String.valueOf(saved.getId()), "date=" + saved.getBrunchDate() + " seatCap=" + saved.getSeatCap());
        return toDto(saved);
    }

    @Transactional
    public BrunchDateDto update(Long id, BrunchDateRequest req) {
        validate(req);
        BrunchDate existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Brunch date not found: " + id));
        if (!existing.getBrunchDate().equals(req.getDate()) && repository.existsByBrunchDate(req.getDate())) {
            throw SiteValidation.conflict("That Sunday is already listed");
        }
        BrunchDate saved = repository.save(apply(existing, req));
        auditService.record("SITE_BRUNCH_DATE_UPDATED", AuditActions.SUCCESS, "SITE_BRUNCH_DATE",
                String.valueOf(saved.getId()), "date=" + saved.getBrunchDate() + " seatCap=" + saved.getSeatCap()
                        + " active=" + saved.isActive());
        return toDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        BrunchDate existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Brunch date not found: " + id));
        if (seatsSold(existing.getBrunchDate()) > 0) {
            throw SiteValidation.conflict("This Sunday has bookings — mark it inactive instead of deleting it");
        }
        repository.delete(existing);
        auditService.record("SITE_BRUNCH_DATE_DELETED", AuditActions.SUCCESS, "SITE_BRUNCH_DATE",
                String.valueOf(id), "date=" + existing.getBrunchDate());
    }

    /** Columns: date (yyyy-MM-dd, a Sunday), seatCap (1-500, default 80), menuNote, active. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            try {
                LocalDate date = LocalDate.parse(row.getOrDefault("date", "").trim());
                String capRaw = row.getOrDefault("seatcap", "").trim();
                String activeRaw = row.getOrDefault("active", "").trim().toLowerCase(Locale.ROOT);
                BrunchDateRequest req = BrunchDateRequest.builder()
                        .date(date)
                        .seatCap(capRaw.isEmpty() ? 80 : Integer.parseInt(capRaw))
                        .menuNote(row.getOrDefault("menunote", ""))
                        .active(activeRaw.isEmpty() || activeRaw.equals("true") || activeRaw.equals("1") || activeRaw.equals("yes"))
                        .build();
                validate(req);
                if (repository.existsByBrunchDate(date)) {
                    result.setSkipped(result.getSkipped() + 1);
                    continue;
                }
                repository.save(apply(new BrunchDate(), req));
                result.setCreated(result.getCreated() + 1);
            } catch (DateTimeParseException e) {
                result.addError(rowNum, "date must be yyyy-MM-dd");
            } catch (NumberFormatException e) {
                result.addError(rowNum, "seatCap must be a whole number");
            } catch (RuntimeException e) {
                result.addError(rowNum, e.getMessage() == null ? "invalid row" : e.getMessage());
            }
        }
        auditService.record("SITE_BRUNCH_DATE_BULK_IMPORT", AuditActions.SUCCESS, "SITE_BRUNCH_DATE", null,
                "created=" + result.getCreated() + " skipped=" + result.getSkipped() + " failed=" + result.getFailed());
        return result;
    }

    private void validate(BrunchDateRequest req) {
        if (req == null || req.getDate() == null) {
            throw SiteValidation.bad("date is required");
        }
        if (req.getDate().getDayOfWeek() != DayOfWeek.SUNDAY) {
            throw SiteValidation.bad("Brunch dates must be Sundays");
        }
        if (req.getSeatCap() == null || req.getSeatCap() < 1 || req.getSeatCap() > 500) {
            throw SiteValidation.bad("seatCap must be between 1 and 500");
        }
    }

    private BrunchDate apply(BrunchDate b, BrunchDateRequest req) {
        b.setBrunchDate(req.getDate());
        b.setSeatCap(req.getSeatCap());
        b.setMenuNote(SiteValidation.optionalText(req.getMenuNote(), "menuNote", 300));
        b.setActive(req.getActive() == null || req.getActive());
        return b;
    }

    private BrunchDateDto toDto(BrunchDate b) {
        int sold = seatsSold(b.getBrunchDate());
        int left = Math.max(0, b.getSeatCap() - sold);
        LocalDateTime closes = bookingClosesAt(b.getBrunchDate());
        boolean open = b.isActive() && SiteHours.now().isBefore(closes)
                && !blackoutService.isBlackout(WORKFLOW, b.getBrunchDate());
        return BrunchDateDto.builder()
                .id(b.getId()).date(b.getBrunchDate()).seatCap(b.getSeatCap()).seatsSold(sold).seatsLeft(left)
                .soldOut(left <= 0).bookingOpen(open && left > 0).bookingClosesAt(closes)
                .menuNote(b.getMenuNote()).active(b.isActive())
                .build();
    }
}
