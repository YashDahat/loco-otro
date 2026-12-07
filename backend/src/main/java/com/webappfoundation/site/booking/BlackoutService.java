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

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Blackout dates: public checks for the booking flows plus admin CRUD, bulk import and audit. */
@Service
public class BlackoutService {

    private static final Set<String> WORKFLOWS = Set.of("table", "brunch", "pickup");

    private final BlackoutDateRepository repository;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public BlackoutService(BlackoutDateRepository repository, SpreadsheetParser spreadsheetParser,
                           AuditService auditService) {
        this.repository = repository;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    public boolean isBlackout(String workflowCode, LocalDate date) {
        if (date == null) {
            return false;
        }
        return repository.findByBlackoutDate(date).stream().anyMatch(b -> appliesTo(b, workflowCode));
    }

    public List<BlackoutDate> upcoming(String workflowCode, LocalDate from) {
        return repository.findByBlackoutDateGreaterThanEqualOrderByBlackoutDateAsc(from).stream()
                .filter(b -> appliesTo(b, workflowCode))
                .toList();
    }

    private static boolean appliesTo(BlackoutDate b, String workflowCode) {
        return b.getWorkflowCode() == null || b.getWorkflowCode().isBlank()
                || b.getWorkflowCode().equalsIgnoreCase(workflowCode);
    }

    // ── Admin ──

    public List<BlackoutDate> adminList() {
        return repository.findAllByOrderByBlackoutDateAsc();
    }

    @Transactional
    public BlackoutDate create(BlackoutDateRequest req) {
        BlackoutDate saved = repository.save(apply(new BlackoutDate(), req));
        auditService.record("SITE_BLACKOUT_CREATED", AuditActions.SUCCESS, "SITE_BLACKOUT",
                String.valueOf(saved.getId()), "date=" + saved.getBlackoutDate() + " workflow=" + saved.getWorkflowCode());
        return saved;
    }

    @Transactional
    public BlackoutDate update(Long id, BlackoutDateRequest req) {
        BlackoutDate existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Blackout date not found: " + id));
        BlackoutDate saved = repository.save(apply(existing, req));
        auditService.record("SITE_BLACKOUT_UPDATED", AuditActions.SUCCESS, "SITE_BLACKOUT",
                String.valueOf(saved.getId()), "date=" + saved.getBlackoutDate() + " workflow=" + saved.getWorkflowCode());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        BlackoutDate existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Blackout date not found: " + id));
        repository.delete(existing);
        auditService.record("SITE_BLACKOUT_DELETED", AuditActions.SUCCESS, "SITE_BLACKOUT",
                String.valueOf(id), "date=" + existing.getBlackoutDate());
    }

    /** Columns: date (yyyy-MM-dd, required), workflowCode (table|brunch|pickup|blank = all), reason. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            String rawDate = row.getOrDefault("date", "").trim();
            LocalDate date;
            try {
                date = LocalDate.parse(rawDate);
            } catch (DateTimeParseException e) {
                result.addError(rowNum, "date must be yyyy-MM-dd");
                continue;
            }
            String wf = row.getOrDefault("workflowcode", "").trim().toLowerCase(Locale.ROOT);
            if (!wf.isEmpty() && !WORKFLOWS.contains(wf)) {
                result.addError(rowNum, "workflowCode must be table, brunch, pickup or blank");
                continue;
            }
            String reason = row.getOrDefault("reason", "").trim();
            if (reason.length() > 200) {
                result.addError(rowNum, "reason must be at most 200 characters");
                continue;
            }
            String wfFinal = wf.isEmpty() ? null : wf;
            boolean duplicate = repository.findByBlackoutDate(date).stream()
                    .anyMatch(b -> (b.getWorkflowCode() == null ? "" : b.getWorkflowCode()).equals(wf));
            if (duplicate) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            repository.save(BlackoutDate.builder().blackoutDate(date).workflowCode(wfFinal)
                    .reason(reason.isEmpty() ? null : reason).build());
            result.setCreated(result.getCreated() + 1);
        }
        auditService.record("SITE_BLACKOUT_BULK_IMPORT", AuditActions.SUCCESS, "SITE_BLACKOUT", null,
                "created=" + result.getCreated() + " skipped=" + result.getSkipped() + " failed=" + result.getFailed());
        return result;
    }

    private BlackoutDate apply(BlackoutDate b, BlackoutDateRequest req) {
        if (req == null || req.getDate() == null) {
            throw SiteValidation.bad("date is required");
        }
        String wf = req.getWorkflowCode() == null ? "" : req.getWorkflowCode().trim().toLowerCase(Locale.ROOT);
        if (!wf.isEmpty() && !WORKFLOWS.contains(wf)) {
            throw SiteValidation.bad("workflowCode must be table, brunch, pickup or blank");
        }
        b.setBlackoutDate(req.getDate());
        b.setWorkflowCode(wf.isEmpty() ? null : wf);
        b.setReason(SiteValidation.optionalText(req.getReason(), "reason", 200));
        return b;
    }
}
