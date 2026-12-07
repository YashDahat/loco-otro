package com.webappfoundation.site.suggestion;

import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.model.LoyaltyEventType;
import com.webappfoundation.service.AuditActions;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.CoinService;
import com.webappfoundation.service.LoyaltyEventService;
import com.webappfoundation.service.SpreadsheetParser;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * "Suggest an idea": signed-in customers submit; the SUGGESTION loyalty event is recorded server-side (the
 * engine applies its own caps and credits coins when the rule earns coins). Admins triage New / Planned / Done
 * with a public note; Done ideas with a note appear on the public "ideas we acted on" list.
 */
@Service
public class SuggestionService {

    private final SuggestionRepository repository;
    private final LoyaltyEventService loyaltyEventService;
    private final CoinService coinService;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public SuggestionService(SuggestionRepository repository, LoyaltyEventService loyaltyEventService,
                             CoinService coinService, SpreadsheetParser spreadsheetParser, AuditService auditService) {
        this.repository = repository;
        this.loyaltyEventService = loyaltyEventService;
        this.coinService = coinService;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    /** Not transactional on purpose: the save, the loyalty record and the balance read each commit on their own. */
    public SuggestionSubmitResultDto submit(Integer userId, SuggestionRequest req) {
        if (req == null) {
            throw SiteValidation.bad("Tell us your idea");
        }
        String text = SiteValidation.requireText(req.getText(), "Your idea", 500);
        if (text.length() < 5) {
            throw SiteValidation.bad("Your idea needs at least 5 characters");
        }
        SuggestionCategory category = req.getCategory() == null ? SuggestionCategory.OTHER : req.getCategory();
        Instant now = Instant.now();
        Suggestion saved = repository.save(Suggestion.builder().userId(userId).text(text).category(category)
                .status(SuggestionStatus.NEW).createdAt(now).updatedAt(now).build());

        BigDecimal before = safeBalance(userId);
        loyaltyEventService.record(userId, LoyaltyEventType.SUGGESTION, null,
                Map.of("suggestionId", saved.getId(), "category", category.name()));
        BigDecimal after = safeBalance(userId);
        BigDecimal earned = after.subtract(before);
        if (earned.signum() < 0) {
            earned = BigDecimal.ZERO;
        }
        auditService.record("SITE_SUGGESTION_SUBMITTED", AuditActions.SUCCESS, "SITE_SUGGESTION",
                String.valueOf(saved.getId()), "category=" + category);
        return SuggestionSubmitResultDto.builder().suggestion(SuggestionDto.from(saved)).coinsEarned(earned).build();
    }

    private BigDecimal safeBalance(Integer userId) {
        try {
            BigDecimal b = coinService.spendable(userId);
            return b == null ? BigDecimal.ZERO : b;
        } catch (RuntimeException e) {
            return BigDecimal.ZERO;
        }
    }

    public List<SuggestionDto> mine(Integer userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(SuggestionDto::from).toList();
    }

    public List<PublicIdeaDto> actedOn() {
        return repository.findByStatusOrderByUpdatedAtDesc(SuggestionStatus.DONE).stream()
                .filter(s -> s.getPublicNote() != null && !s.getPublicNote().isBlank())
                .limit(50)
                .map(s -> PublicIdeaDto.builder().id(s.getId()).text(s.getText()).category(s.getCategory())
                        .publicNote(s.getPublicNote()).updatedAt(s.getUpdatedAt()).build())
                .toList();
    }

    // ── Admin ──

    public List<SuggestionDto> adminList() {
        return repository.findAllByOrderByCreatedAtDesc().stream().map(SuggestionDto::from).toList();
    }

    @Transactional
    public SuggestionDto update(Long id, SuggestionAdminUpdateRequest req) {
        Suggestion s = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found: " + id));
        if (req == null) {
            throw SiteValidation.bad("Request body is required");
        }
        if (req.getStatus() != null) {
            s.setStatus(req.getStatus());
        }
        if (req.getCategory() != null) {
            s.setCategory(req.getCategory());
        }
        if (req.getPublicNote() != null) {
            s.setPublicNote(SiteValidation.optionalText(req.getPublicNote(), "publicNote", 500));
        }
        s.setUpdatedAt(Instant.now());
        Suggestion saved = repository.save(s);
        auditService.record("SITE_SUGGESTION_UPDATED", AuditActions.SUCCESS, "SITE_SUGGESTION",
                String.valueOf(id), "status=" + saved.getStatus() + " category=" + saved.getCategory());
        return SuggestionDto.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        Suggestion s = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found: " + id));
        repository.delete(s);
        auditService.record("SITE_SUGGESTION_DELETED", AuditActions.SUCCESS, "SITE_SUGGESTION",
                String.valueOf(id), "deleted");
    }

    /** Columns: text* (5-500), category (FOOD|DRINK|SERVICE|OTHER), status (NEW|PLANNED|DONE), publicNote. No reward. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            try {
                String text = row.getOrDefault("text", "").trim();
                if (text.length() < 5 || text.length() > 500) {
                    result.addError(rowNum, "text must be 5-500 characters");
                    continue;
                }
                if (repository.existsByText(text)) {
                    result.setSkipped(result.getSkipped() + 1);
                    continue;
                }
                String cat = row.getOrDefault("category", "").trim().toUpperCase(Locale.ROOT);
                String st = row.getOrDefault("status", "").trim().toUpperCase(Locale.ROOT);
                String note = row.getOrDefault("publicnote", "").trim();
                Instant now = Instant.now();
                repository.save(Suggestion.builder().text(text)
                        .category(cat.isEmpty() ? SuggestionCategory.OTHER : SuggestionCategory.valueOf(cat))
                        .status(st.isEmpty() ? SuggestionStatus.NEW : SuggestionStatus.valueOf(st))
                        .publicNote(note.isEmpty() ? null : SiteValidation.optionalText(note, "publicNote", 500))
                        .createdAt(now).updatedAt(now).build());
                result.setCreated(result.getCreated() + 1);
            } catch (IllegalArgumentException e) {
                result.addError(rowNum, "category must be FOOD/DRINK/SERVICE/OTHER and status NEW/PLANNED/DONE");
            } catch (RuntimeException e) {
                result.addError(rowNum, e.getMessage() == null ? "invalid row" : e.getMessage());
            }
        }
        auditService.record("SITE_SUGGESTION_BULK_IMPORT", AuditActions.SUCCESS, "SITE_SUGGESTION", null,
                "created=" + result.getCreated() + " skipped=" + result.getSkipped() + " failed=" + result.getFailed());
        return result;
    }
}
