package com.webappfoundation.site.bar;

import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.service.AuditActions;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.SpreadsheetParser;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Bar board ("What's pouring"): public list + admin CRUD, bulk import and audit. */
@Service
public class BarTapService {

    private final BarTapRepository repository;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public BarTapService(BarTapRepository repository, SpreadsheetParser spreadsheetParser, AuditService auditService) {
        this.repository = repository;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    public List<BarTap> publicBoard() {
        return repository.findByAvailableTrueOrderBySortOrderAscNameAsc();
    }

    public List<BarTap> adminList() {
        return repository.findAllByOrderBySortOrderAscNameAsc();
    }

    @Transactional
    public BarTap create(BarTapRequest req) {
        BarTap saved = repository.save(apply(new BarTap(), req));
        auditService.record("SITE_BAR_TAP_CREATED", AuditActions.SUCCESS, "SITE_BAR_TAP",
                String.valueOf(saved.getId()), "name=" + saved.getName());
        return saved;
    }

    @Transactional
    public BarTap update(Long id, BarTapRequest req) {
        BarTap existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bar board entry not found: " + id));
        BarTap saved = repository.save(apply(existing, req));
        auditService.record("SITE_BAR_TAP_UPDATED", AuditActions.SUCCESS, "SITE_BAR_TAP",
                String.valueOf(saved.getId()), "name=" + saved.getName() + " available=" + saved.isAvailable());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        BarTap existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bar board entry not found: " + id));
        repository.delete(existing);
        auditService.record("SITE_BAR_TAP_DELETED", AuditActions.SUCCESS, "SITE_BAR_TAP",
                String.valueOf(id), "name=" + existing.getName());
    }

    /** Columns: name*, style, note, available (default true), sortOrder (default 100). Existing names skipped. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            try {
                String name = row.getOrDefault("name", "").trim();
                if (name.isEmpty()) {
                    result.addError(rowNum, "name is required");
                    continue;
                }
                if (repository.existsByNameIgnoreCase(name)) {
                    result.setSkipped(result.getSkipped() + 1);
                    continue;
                }
                String availableRaw = row.getOrDefault("available", "").trim().toLowerCase(Locale.ROOT);
                String sortRaw = row.getOrDefault("sortorder", "").trim();
                BarTapRequest req = BarTapRequest.builder()
                        .name(name)
                        .style(row.getOrDefault("style", ""))
                        .note(row.getOrDefault("note", ""))
                        .available(availableRaw.isEmpty() || availableRaw.equals("true") || availableRaw.equals("1") || availableRaw.equals("yes"))
                        .sortOrder(sortRaw.isEmpty() ? 100 : Integer.parseInt(sortRaw))
                        .build();
                repository.save(apply(new BarTap(), req));
                result.setCreated(result.getCreated() + 1);
            } catch (NumberFormatException e) {
                result.addError(rowNum, "sortOrder must be a whole number");
            } catch (RuntimeException e) {
                result.addError(rowNum, e.getMessage() == null ? "invalid row" : e.getMessage());
            }
        }
        auditService.record("SITE_BAR_TAP_BULK_IMPORT", AuditActions.SUCCESS, "SITE_BAR_TAP", null,
                "created=" + result.getCreated() + " skipped=" + result.getSkipped() + " failed=" + result.getFailed());
        return result;
    }

    private BarTap apply(BarTap t, BarTapRequest req) {
        if (req == null) {
            throw SiteValidation.bad("Request body is required");
        }
        t.setName(SiteValidation.requireText(req.getName(), "name", 80));
        t.setStyle(SiteValidation.optionalText(req.getStyle(), "style", 80));
        t.setNote(SiteValidation.optionalText(req.getNote(), "note", 200));
        t.setAvailable(req.getAvailable() == null || req.getAvailable());
        t.setSortOrder(req.getSortOrder() == null ? 100 : req.getSortOrder());
        return t;
    }
}
