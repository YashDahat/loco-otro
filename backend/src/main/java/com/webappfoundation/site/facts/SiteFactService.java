package com.webappfoundation.site.facts;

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
import java.util.regex.Pattern;

/** Site facts: public read + admin CRUD, bulk import and audit. */
@Service
public class SiteFactService {

    private static final Pattern KEY = Pattern.compile("^[a-z0-9_]{2,60}$");

    private final SiteFactRepository repository;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public SiteFactService(SiteFactRepository repository, SpreadsheetParser spreadsheetParser, AuditService auditService) {
        this.repository = repository;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    public List<SiteFact> list() {
        return repository.findAllByOrderBySortOrderAscFactKeyAsc();
    }

    @Transactional
    public SiteFact create(SiteFactRequest req) {
        String key = validKey(req);
        if (repository.existsByFactKey(key)) {
            throw SiteValidation.conflict("A fact with key '" + key + "' already exists");
        }
        SiteFact saved = repository.save(apply(SiteFact.builder().factKey(key).build(), req));
        auditService.record("SITE_FACT_CREATED", AuditActions.SUCCESS, "SITE_FACT", String.valueOf(saved.getId()),
                "key=" + key);
        return saved;
    }

    @Transactional
    public SiteFact update(Long id, SiteFactRequest req) {
        SiteFact existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Site fact not found: " + id));
        String key = validKey(req);
        if (!key.equals(existing.getFactKey()) && repository.existsByFactKey(key)) {
            throw SiteValidation.conflict("A fact with key '" + key + "' already exists");
        }
        existing.setFactKey(key);
        SiteFact saved = repository.save(apply(existing, req));
        auditService.record("SITE_FACT_UPDATED", AuditActions.SUCCESS, "SITE_FACT", String.valueOf(saved.getId()),
                "key=" + key);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        SiteFact existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Site fact not found: " + id));
        repository.delete(existing);
        auditService.record("SITE_FACT_DELETED", AuditActions.SUCCESS, "SITE_FACT", String.valueOf(id),
                "key=" + existing.getFactKey());
    }

    /** Columns: key*, value*, label, sortOrder. Existing keys are skipped. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            try {
                String sortRaw = row.getOrDefault("sortorder", "").trim();
                SiteFactRequest req = SiteFactRequest.builder()
                        .key(row.getOrDefault("key", ""))
                        .label(row.getOrDefault("label", ""))
                        .value(row.getOrDefault("value", ""))
                        .sortOrder(sortRaw.isEmpty() ? 100 : Integer.parseInt(sortRaw))
                        .build();
                String key = validKey(req);
                if (repository.existsByFactKey(key)) {
                    result.setSkipped(result.getSkipped() + 1);
                    continue;
                }
                repository.save(apply(SiteFact.builder().factKey(key).build(), req));
                result.setCreated(result.getCreated() + 1);
            } catch (NumberFormatException e) {
                result.addError(rowNum, "sortOrder must be a whole number");
            } catch (RuntimeException e) {
                result.addError(rowNum, e.getMessage() == null ? "invalid row" : e.getMessage());
            }
        }
        auditService.record("SITE_FACT_BULK_IMPORT", AuditActions.SUCCESS, "SITE_FACT", null,
                "created=" + result.getCreated() + " skipped=" + result.getSkipped() + " failed=" + result.getFailed());
        return result;
    }

    private String validKey(SiteFactRequest req) {
        if (req == null || req.getKey() == null) {
            throw SiteValidation.bad("key is required");
        }
        String key = req.getKey().trim().toLowerCase(Locale.ROOT);
        if (!KEY.matcher(key).matches()) {
            throw SiteValidation.bad("key must be 2-60 lowercase letters, digits or underscores");
        }
        return key;
    }

    private SiteFact apply(SiteFact f, SiteFactRequest req) {
        f.setLabel(SiteValidation.optionalText(req.getLabel(), "label", 80));
        f.setFactValue(SiteValidation.requireText(req.getValue(), "value", 1000));
        f.setSortOrder(req.getSortOrder() == null ? 100 : req.getSortOrder());
        return f;
    }
}
