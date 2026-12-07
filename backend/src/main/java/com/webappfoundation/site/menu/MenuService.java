package com.webappfoundation.site.menu;

import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.dto.ProductDto;
import com.webappfoundation.dto.UpsertProductRequest;
import com.webappfoundation.model.BranchScope;
import com.webappfoundation.model.Product;
import com.webappfoundation.repository.ProductRepository;
import com.webappfoundation.service.AuditActions;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.ProductService;
import com.webappfoundation.service.SpreadsheetParser;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The site menu over the foundation Product catalog: products carry name/price/category/workflowCode/active,
 * MenuMeta carries veg/tags/dayPart/priceConfirmed/lunchSet/ageRestricted. Product writes go through the
 * fenced ProductService (audited PRODUCT_*), menu extras are audited SITE_MENU_*.
 */
@Service
public class MenuService {

    public static final Set<String> TAGS = Set.of("VEGAN", "GF", "SPICY");
    public static final Set<String> WORKFLOWS = Set.of("table", "brunch", "pickup");

    private final ProductRepository productRepository;
    private final ProductService productService;
    private final MenuMetaRepository metaRepository;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public MenuService(ProductRepository productRepository, ProductService productService,
                       MenuMetaRepository metaRepository, SpreadsheetParser spreadsheetParser,
                       AuditService auditService) {
        this.productRepository = productRepository;
        this.productService = productService;
        this.metaRepository = metaRepository;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    // ── Public ──

    public List<MenuItemDto> publicMenu(String workflowCode, String category) {
        List<Product> products = productRepository.findByActiveTrue().stream()
                .filter(p -> workflowCode == null || workflowCode.isBlank() || workflowCode.equalsIgnoreCase(p.getWorkflowCode()))
                .filter(p -> category == null || category.isBlank() || category.equalsIgnoreCase(p.getCategory()))
                .toList();
        return toDtos(products);
    }

    public Map<Long, MenuMeta> metaFor(Collection<Long> productIds) {
        Map<Long, MenuMeta> out = new HashMap<>();
        if (productIds == null || productIds.isEmpty()) {
            return out;
        }
        for (MenuMeta m : metaRepository.findByProductIdIn(productIds)) {
            out.put(m.getProductId(), m);
        }
        return out;
    }

    // ── Admin ──

    public List<MenuItemDto> adminList() {
        return toDtos(productRepository.findAll());
    }

    @Transactional
    public MenuItemDto create(MenuItemRequest req) {
        validate(req);
        ProductDto created = productService.create(toUpsert(req, null));
        MenuMeta meta = applyMeta(MenuMeta.builder().productId(created.getId()).build(), req);
        metaRepository.save(meta);
        auditService.record("SITE_MENU_ITEM_CREATED", AuditActions.SUCCESS, "PRODUCT",
                String.valueOf(created.getId()), "name=" + created.getName() + " workflow=" + created.getWorkflowCode());
        return toDto(productRepository.findById(created.getId()).orElseThrow(), meta);
    }

    @Transactional
    public MenuItemDto update(Long productId, MenuItemRequest req) {
        validate(req);
        ProductDto existing = productService.getById(productId);
        ProductDto updated = productService.update(productId, toUpsert(req, existing));
        MenuMeta meta = metaRepository.findByProductId(productId)
                .orElseGet(() -> MenuMeta.builder().productId(productId).build());
        meta = metaRepository.save(applyMeta(meta, req));
        auditService.record("SITE_MENU_ITEM_UPDATED", AuditActions.SUCCESS, "PRODUCT",
                String.valueOf(productId), "name=" + updated.getName() + " price=" + updated.getPrice()
                        + " active=" + updated.isActive() + " priceConfirmed=" + meta.isPriceConfirmed());
        return toDto(productRepository.findById(productId).orElseThrow(), meta);
    }

    @Transactional
    public void delete(Long productId) {
        metaRepository.findByProductId(productId).ifPresent(metaRepository::delete);
        productService.delete(productId);
        auditService.record("SITE_MENU_ITEM_DELETED", AuditActions.SUCCESS, "PRODUCT",
                String.valueOf(productId), "deleted menu item");
    }

    /**
     * Columns: name*, price*, category, workflowCode (pickup|table|brunch, default pickup), description,
     * veg (true/false), tags (VEGAN|GF|SPICY separated by ; or |), dayPart (DAY|NIGHT|ALL), priceConfirmed,
     * lunchSet, ageRestricted, active (default true), priceNote, sortOrder. Existing names are skipped.
     * Deliberately NOT one transaction: each row's product create commits on its own, so one bad row (e.g. a
     * slug clash rejected by ProductService) can't mark the whole import rollback-only.
     */
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            try {
                String name = row.getOrDefault("name", "").trim();
                String priceRaw = row.getOrDefault("price", "").trim();
                if (name.isEmpty() || priceRaw.isEmpty()) {
                    result.addError(rowNum, "name and price are required");
                    continue;
                }
                if (productRepository.existsByNameIgnoreCase(name)) {
                    result.setSkipped(result.getSkipped() + 1);
                    continue;
                }
                String wf = row.getOrDefault("workflowcode", "").trim().toLowerCase(Locale.ROOT);
                String tagsRaw = row.getOrDefault("tags", "").trim();
                String dayPartRaw = row.getOrDefault("daypart", "").trim().toUpperCase(Locale.ROOT);
                String vegRaw = row.getOrDefault("veg", "").trim();
                String activeRaw = row.getOrDefault("active", "").trim();
                String sortRaw = row.getOrDefault("sortorder", "").trim();
                MenuItemRequest req = MenuItemRequest.builder()
                        .name(name)
                        .price(new BigDecimal(priceRaw))
                        .category(row.getOrDefault("category", ""))
                        .workflowCode(wf.isEmpty() ? "pickup" : wf)
                        .description(row.getOrDefault("description", ""))
                        .veg(vegRaw.isEmpty() ? null : truthy(vegRaw))
                        .tags(tagsRaw.isEmpty() ? List.of() : Arrays.asList(tagsRaw.split("[;|,]")))
                        .dayPart(dayPartRaw.isEmpty() ? DayPart.ALL : DayPart.valueOf(dayPartRaw))
                        .priceConfirmed(truthy(row.getOrDefault("priceconfirmed", "")))
                        .lunchSet(truthy(row.getOrDefault("lunchset", "")))
                        .ageRestricted(truthy(row.getOrDefault("agerestricted", "")))
                        .active(activeRaw.isEmpty() || truthy(activeRaw))
                        .priceNote(row.getOrDefault("pricenote", ""))
                        .sortOrder(sortRaw.isEmpty() ? 100 : Integer.parseInt(sortRaw))
                        .build();
                validate(req);
                ProductDto created = productService.create(toUpsert(req, null));
                metaRepository.save(applyMeta(MenuMeta.builder().productId(created.getId()).build(), req));
                result.setCreated(result.getCreated() + 1);
            } catch (NumberFormatException e) {
                result.addError(rowNum, "price and sortOrder must be numbers");
            } catch (IllegalArgumentException e) {
                result.addError(rowNum, "dayPart must be DAY, NIGHT or ALL");
            } catch (RuntimeException e) {
                result.addError(rowNum, e.getMessage() == null ? "invalid row" : e.getMessage());
            }
        }
        auditService.record("SITE_MENU_BULK_IMPORT", AuditActions.SUCCESS, "PRODUCT", null,
                "created=" + result.getCreated() + " skipped=" + result.getSkipped() + " failed=" + result.getFailed());
        return result;
    }

    // ── Helpers ──

    private void validate(MenuItemRequest req) {
        if (req == null) {
            throw SiteValidation.bad("Request body is required");
        }
        SiteValidation.requireText(req.getName(), "name", 120);
        if (req.getPrice() == null || req.getPrice().signum() < 0 || req.getPrice().compareTo(new BigDecimal("100000")) > 0) {
            throw SiteValidation.bad("price must be between 0 and 100000");
        }
        String wf = req.getWorkflowCode() == null ? "" : req.getWorkflowCode().trim().toLowerCase(Locale.ROOT);
        if (!WORKFLOWS.contains(wf)) {
            throw SiteValidation.bad("workflowCode must be pickup, table or brunch");
        }
        if (req.getTags() != null) {
            for (String t : req.getTags()) {
                String tag = t == null ? "" : t.trim().toUpperCase(Locale.ROOT);
                if (!tag.isEmpty() && !TAGS.contains(tag)) {
                    throw SiteValidation.bad("tags may only be VEGAN, GF or SPICY");
                }
            }
        }
        SiteValidation.optionalText(req.getDescription(), "description", 1000);
        SiteValidation.optionalText(req.getPriceNote(), "priceNote", 80);
    }

    private UpsertProductRequest toUpsert(MenuItemRequest req, ProductDto existing) {
        UpsertProductRequest.UpsertProductRequestBuilder b = UpsertProductRequest.builder()
                .name(req.getName().trim())
                .slug(req.getSlug())
                .description(req.getDescription())
                .price(req.getPrice())
                .category(req.getCategory())
                .active(req.getActive() == null || req.getActive())
                .workflowCode(req.getWorkflowCode().trim().toLowerCase(Locale.ROOT))
                .imageUrl(req.getImageUrl());
        if (existing != null) {
            b.branchScope(existing.getBranchScope() == null ? BranchScope.GLOBAL : existing.getBranchScope())
                    .availableBranchIds(existing.getAvailableBranchIds() == null ? null
                            : new LinkedHashSet<>(existing.getAvailableBranchIds()))
                    .stockTracked(existing.isStockTracked())
                    .stockPerBranch(existing.isStockPerBranch())
                    .stock(existing.getStock())
                    .images(existing.getImages() == null ? null : new ArrayList<>(existing.getImages()))
                    .features(existing.getFeatures() == null ? null : new ArrayList<>(existing.getFeatures()));
            if (req.getImageUrl() == null) {
                b.imageUrl(existing.getImageUrl());
            }
        } else {
            b.branchScope(BranchScope.GLOBAL).stockTracked(false);
        }
        return b.build();
    }

    private MenuMeta applyMeta(MenuMeta m, MenuItemRequest req) {
        m.setVeg(req.getVeg());
        m.setTags(joinTags(req.getTags()));
        m.setDayPart(req.getDayPart() == null ? DayPart.ALL : req.getDayPart());
        m.setPriceConfirmed(Boolean.TRUE.equals(req.getPriceConfirmed()));
        m.setLunchSet(Boolean.TRUE.equals(req.getLunchSet()));
        m.setAgeRestricted(Boolean.TRUE.equals(req.getAgeRestricted()));
        m.setPriceNote(SiteValidation.optionalText(req.getPriceNote(), "priceNote", 80));
        m.setSortOrder(req.getSortOrder() == null ? 100 : req.getSortOrder());
        return m;
    }

    private static String joinTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        LinkedHashSet<String> clean = new LinkedHashSet<>();
        for (String t : tags) {
            String tag = t == null ? "" : t.trim().toUpperCase(Locale.ROOT);
            if (!tag.isEmpty()) {
                clean.add(tag);
            }
        }
        return clean.isEmpty() ? null : String.join(",", clean);
    }

    private List<MenuItemDto> toDtos(List<Product> products) {
        Map<Long, MenuMeta> meta = metaFor(products.stream().map(Product::getId).toList());
        return products.stream()
                .map(p -> toDto(p, meta.get(p.getId())))
                .sorted(Comparator.comparing((MenuItemDto d) -> d.getSortOrder() == null ? 100 : d.getSortOrder())
                        .thenComparing(MenuItemDto::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private MenuItemDto toDto(Product p, MenuMeta m) {
        List<String> tags = m == null || m.getTags() == null || m.getTags().isBlank() ? List.of()
                : Arrays.stream(m.getTags().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return MenuItemDto.builder()
                .id(p.getId()).itemType("PRODUCT").slug(p.getSlug()).name(p.getName())
                .description(p.getDescription()).price(p.getPrice()).category(p.getCategory())
                .imageUrl(p.getImageUrl()).workflowCode(p.getWorkflowCode()).active(p.isActive())
                .veg(m == null ? null : m.getVeg()).tags(tags)
                .dayPart(m == null ? DayPart.ALL : m.getDayPart())
                .priceConfirmed(m != null && m.isPriceConfirmed())
                .lunchSet(m != null && m.isLunchSet())
                .ageRestricted(m != null && m.isAgeRestricted())
                .priceNote(m == null ? null : m.getPriceNote())
                .sortOrder(m == null ? 100 : m.getSortOrder())
                .build();
    }

    private static boolean truthy(String v) {
        String s = v == null ? "" : v.trim().toLowerCase(Locale.ROOT);
        return s.equals("true") || s.equals("1") || s.equals("yes");
    }
}
