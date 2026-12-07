package com.webappfoundation.site.booking;

import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.service.AuditActions;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.SpreadsheetParser;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Seating capacity rows: lookup for availability plus admin CRUD, bulk import and audit. */
@Service
public class BookingCapacityService {

    private final BookingCapacityRepository repository;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public BookingCapacityService(BookingCapacityRepository repository, SpreadsheetParser spreadsheetParser,
                                  AuditService auditService) {
        this.repository = repository;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    /** Covers per slot for a seating on that weekday (weekday row wins over the all-days row); null = not bookable. */
    public Integer capacityFor(Seating seating, DayOfWeek day) {
        List<BookingCapacity> rows = repository.findBySeatingAndActiveTrue(seating);
        Integer all = null;
        for (BookingCapacity c : rows) {
            if (c.getDayOfWeek() != null && c.getDayOfWeek() == day.getValue()) {
                return c.getCapacityCovers();
            }
            if (c.getDayOfWeek() == null && all == null) {
                all = c.getCapacityCovers();
            }
        }
        return all;
    }

    public List<Seating> activeSeatings() {
        return repository.findByActiveTrue().stream().map(BookingCapacity::getSeating).distinct().sorted().toList();
    }

    // ── Admin ──

    public List<BookingCapacity> adminList() {
        return repository.findAll();
    }

    @Transactional
    public BookingCapacity create(BookingCapacityRequest req) {
        BookingCapacity saved = repository.save(apply(new BookingCapacity(), req));
        auditService.record("SITE_CAPACITY_CREATED", AuditActions.SUCCESS, "SITE_CAPACITY",
                String.valueOf(saved.getId()), describe(saved));
        return saved;
    }

    @Transactional
    public BookingCapacity update(Long id, BookingCapacityRequest req) {
        BookingCapacity existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Capacity row not found: " + id));
        BookingCapacity saved = repository.save(apply(existing, req));
        auditService.record("SITE_CAPACITY_UPDATED", AuditActions.SUCCESS, "SITE_CAPACITY",
                String.valueOf(saved.getId()), describe(saved));
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        BookingCapacity existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Capacity row not found: " + id));
        repository.delete(existing);
        auditService.record("SITE_CAPACITY_DELETED", AuditActions.SUCCESS, "SITE_CAPACITY",
                String.valueOf(id), describe(existing));
    }

    /** Columns: seating (INDOOR|OUTDOOR|BAR), capacityCovers (1-500), slotMinutes (default 30), dayOfWeek (1-7 or blank), active. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            try {
                Seating seating = Seating.valueOf(row.getOrDefault("seating", "").trim().toUpperCase(Locale.ROOT));
                Integer covers = Integer.parseInt(row.getOrDefault("capacitycovers", "").trim());
                String slotRaw = row.getOrDefault("slotminutes", "").trim();
                String dowRaw = row.getOrDefault("dayofweek", "").trim();
                String activeRaw = row.getOrDefault("active", "").trim();
                BookingCapacityRequest req = BookingCapacityRequest.builder()
                        .seating(seating)
                        .capacityCovers(covers)
                        .slotMinutes(slotRaw.isEmpty() ? 30 : Integer.parseInt(slotRaw))
                        .dayOfWeek(dowRaw.isEmpty() ? null : Integer.parseInt(dowRaw))
                        .active(activeRaw.isEmpty() || truthy(activeRaw))
                        .build();
                repository.save(apply(new BookingCapacity(), req));
                result.setCreated(result.getCreated() + 1);
            } catch (IllegalArgumentException e) {
                result.addError(rowNum, "seating must be INDOOR/OUTDOOR/BAR and numbers must be whole numbers");
            } catch (RuntimeException e) {
                result.addError(rowNum, e.getMessage() == null ? "invalid row" : e.getMessage());
            }
        }
        auditService.record("SITE_CAPACITY_BULK_IMPORT", AuditActions.SUCCESS, "SITE_CAPACITY", null,
                "created=" + result.getCreated() + " failed=" + result.getFailed());
        return result;
    }

    private BookingCapacity apply(BookingCapacity c, BookingCapacityRequest req) {
        if (req == null || req.getSeating() == null) {
            throw SiteValidation.bad("seating is required");
        }
        if (req.getCapacityCovers() == null || req.getCapacityCovers() < 1 || req.getCapacityCovers() > 500) {
            throw SiteValidation.bad("capacityCovers must be between 1 and 500");
        }
        int slot = req.getSlotMinutes() == null ? 30 : req.getSlotMinutes();
        if (slot != 30) {
            throw SiteValidation.bad("slotMinutes must be 30 (slots are every 30 minutes)");
        }
        if (req.getDayOfWeek() != null && (req.getDayOfWeek() < 1 || req.getDayOfWeek() > 7)) {
            throw SiteValidation.bad("dayOfWeek must be 1 (Monday) to 7 (Sunday) or empty");
        }
        c.setSeating(req.getSeating());
        c.setCapacityCovers(req.getCapacityCovers());
        c.setSlotMinutes(slot);
        c.setDayOfWeek(req.getDayOfWeek());
        c.setActive(req.getActive() == null || req.getActive());
        return c;
    }

    private static String describe(BookingCapacity c) {
        return "seating=" + c.getSeating() + " covers=" + c.getCapacityCovers() + " day=" + c.getDayOfWeek()
                + " active=" + c.isActive();
    }

    private static boolean truthy(String v) {
        String s = v.trim().toLowerCase(Locale.ROOT);
        return s.equals("true") || s.equals("1") || s.equals("yes");
    }
}
