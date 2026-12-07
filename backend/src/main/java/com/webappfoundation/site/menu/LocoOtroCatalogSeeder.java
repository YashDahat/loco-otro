package com.webappfoundation.site.menu;

import com.webappfoundation.model.BranchScope;
import com.webappfoundation.model.Product;
import com.webappfoundation.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Seeds Loco Otro's sellables (idempotent by slug): the two ₹0 table-booking items, the two Sunday Brunch
 * passes and the pickup menu. Dish names come from reviews/District; every price is a placeholder
 * (priceConfirmed=false) and the three lunch sets start inactive until the owner confirms them.
 */
@Component
@Order(20)
public class LocoOtroCatalogSeeder {

    private static final Logger log = LoggerFactory.getLogger(LocoOtroCatalogSeeder.class);

    private final ProductRepository productRepository;
    private final MenuMetaRepository metaRepository;

    public LocoOtroCatalogSeeder(ProductRepository productRepository, MenuMetaRepository metaRepository) {
        this.productRepository = productRepository;
        this.metaRepository = metaRepository;
    }

    private record Item(String slug, String name, String category, String workflow, int price, Boolean veg,
                        DayPart dayPart, boolean active, boolean lunchSet, boolean ageRestricted, String priceNote,
                        int sortOrder, String description) {
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(20)
    public void seed() {
        int created = 0;
        for (Item item : items()) {
            try {
                created += ensure(item);
            } catch (RuntimeException e) {
                log.warn("Catalog seed skipped {}: {}", item.slug(), e.getMessage());
            }
        }
        if (created > 0) {
            log.info("Seeded {} Loco Otro catalog item(s)", created);
        }
    }

    private int ensure(Item item) {
        Product product = productRepository.findBySlug(item.slug()).orElse(null);
        int created = 0;
        if (product == null) {
            if (productRepository.existsByNameIgnoreCase(item.name())) {
                return 0;
            }
            Instant now = Instant.now();
            product = productRepository.save(Product.builder()
                    .name(item.name()).slug(item.slug()).description(item.description())
                    .price(BigDecimal.valueOf(item.price())).category(item.category())
                    .branchScope(BranchScope.GLOBAL).availableBranchIds(new LinkedHashSet<>())
                    .stockTracked(false).stockPerBranch(false).reserved(0)
                    .images(new ArrayList<>()).features(new ArrayList<>()).variants(new ArrayList<>())
                    .active(item.active()).workflowCode(item.workflow())
                    .createdAt(now).updatedAt(now)
                    .build());
            created = 1;
        }
        if (metaRepository.findByProductId(product.getId()).isEmpty()) {
            metaRepository.save(MenuMeta.builder()
                    .productId(product.getId()).veg(item.veg()).dayPart(item.dayPart())
                    .priceConfirmed(false).lunchSet(item.lunchSet()).ageRestricted(item.ageRestricted())
                    .priceNote(item.priceNote()).sortOrder(item.sortOrder())
                    .build());
        }
        return created;
    }

    private static List<Item> items() {
        List<Item> list = new ArrayList<>();
        // ── table (₹0 booking items; party size is an input) ──
        list.add(new Item("table-standard", "Table for 1–8", "Table booking", "table", 0, null, DayPart.ALL, true,
                false, false, "Free to book", 1, "Reserve indoor, outdoor or bar seating for up to 8 guests."));
        list.add(new Item("table-group", "Group table 9–30 (manager confirms)", "Table booking", "table", 0, null,
                DayPart.ALL, true, false, false, "Free to book", 2,
                "For groups, office teams and celebrations of 9 to 30 guests. Our manager confirms the setup with you."));
        // ── brunch (per person, placeholders until the owner confirms) ──
        list.add(new Item("brunch-food", "Brunch: Unlimited Food", "Sunday Brunch", "brunch", 1499, null, DayPart.DAY,
                true, false, false, "per person + taxes", 1, "Sunday Brunch pass with unlimited food."));
        list.add(new Item("brunch-bar", "Brunch: Food + Craft Beer/Wine", "Sunday Brunch", "brunch", 2499, null,
                DayPart.DAY, true, false, true, "per person + taxes · 25+ only", 2,
                "Sunday Brunch pass with unlimited food plus craft beer or wine, served on premises to guests aged 25 and over."));
        // ── pickup menu (placeholder prices) ──
        list.add(dish("avocado-toast", "Avocado Toast", "Breakfast", 395, true, DayPart.DAY, 10));
        list.add(dish("classic-nachos", "Classic Nachos", "Tapas", 325, true, DayPart.ALL, 20));
        list.add(dish("eggplant-feta-rolls", "Eggplant Feta Rolls", "Tapas", 375, true, DayPart.ALL, 21));
        list.add(dish("grilled-paneer-herb-dressing", "Grilled Paneer with Herb Dressing", "Tapas", 395, true, DayPart.ALL, 22));
        list.add(dish("halloumi-grill", "Halloumi Grill", "Tapas", 445, true, DayPart.ALL, 23));
        list.add(dish("veg-empanadas", "Veg Empanadas", "Tapas", 345, true, DayPart.ALL, 24));
        list.add(dish("mezze-platter", "Mezze Platter", "Sharing", 545, true, DayPart.ALL, 30));
        list.add(dish("chicken-tacos", "Chicken Tacos", "Tacos", 395, false, DayPart.ALL, 40));
        list.add(dish("grilled-meat-tacos", "Grilled Meat Tacos", "Tacos", 445, false, DayPart.NIGHT, 41));
        list.add(dish("charred-prawn-tacos", "Charred Prawn Tacos", "Tacos", 495, false, DayPart.NIGHT, 42));
        list.add(dish("veg-flatbread", "Veg Flatbread", "Flatbreads", 425, true, DayPart.ALL, 50));
        list.add(dish("chicken-lasagna", "Chicken Lasagna", "Mains", 545, false, DayPart.ALL, 60));
        list.add(dish("veg-lasagna", "Veg Lasagna", "Mains", 495, true, DayPart.ALL, 61));
        list.add(dish("bhetki-fish", "Bhetki Fish", "Mains", 645, false, DayPart.NIGHT, 62));
        list.add(dish("grilled-chicken-breast", "Grilled Chicken Breast", "Mains", 545, false, DayPart.ALL, 63));
        list.add(dish("jamun-sorbet", "Jamun Sorbet", "Desserts", 245, true, DayPart.ALL, 70));
        list.add(dish("tiramisu-gelato", "Tiramisu Gelato", "Desserts", 275, true, DayPart.ALL, 71));
        list.add(dish("coffee-gelato", "Coffee Gelato", "Desserts", 245, true, DayPart.ALL, 72));
        list.add(dish("tepache", "Tepache", "Drinks (non-alcoholic)", 225, true, DayPart.ALL, 80));
        list.add(dish("cappuccino", "Cappuccino", "Coffee", 195, true, DayPart.DAY, 90));
        // ── office lunch sets (inactive until the owner confirms) ──
        list.add(new Item("taco-lunch-set", "Taco Lunch Set", "Lunch sets", "pickup", 549, null, DayPart.DAY, false,
                true, false, null, 5, "Weekday office lunch set built around our tacos. Pickup Mon and Wed–Fri, 12:00–15:30."));
        list.add(new Item("flatbread-lunch-set", "Flatbread Lunch Set", "Lunch sets", "pickup", 499, null, DayPart.DAY,
                false, true, false, null, 6, "Weekday office lunch set built around a flatbread. Pickup Mon and Wed–Fri, 12:00–15:30."));
        list.add(new Item("student-set", "Student Set", "Lunch sets", "pickup", 349, null, DayPart.DAY, false, true,
                false, null, 7, "Weekday value set for students. Pickup Mon and Wed–Fri, 12:00–15:30."));
        return list;
    }

    private static Item dish(String slug, String name, String category, int price, boolean veg, DayPart dayPart,
                             int sortOrder) {
        return new Item(slug, name, category, "pickup", price, veg, dayPart, true, false, false, null, sortOrder, null);
    }
}
