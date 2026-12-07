package com.webappfoundation.site.menu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Menu extras for a foundation Product (side table keyed by productId): veg flag, tags (VEGAN/GF/SPICY),
 * day part, whether the price is confirmed by the owner, lunch-set flag, 25+ age restriction and a price note.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "site_menu_meta")
public class MenuMeta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false, unique = true)
    private Long productId;

    @Column(name = "is_veg")
    private Boolean veg;

    /** Comma-separated tags, e.g. "VEGAN,GF". */
    @Column(name = "tag_list", length = 200)
    private String tags;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "day_part", nullable = false)
    private DayPart dayPart = DayPart.ALL;

    @Column(name = "price_confirmed", nullable = false)
    private boolean priceConfirmed;

    @Column(name = "lunch_set", nullable = false)
    private boolean lunchSet;

    @Column(name = "age_restricted", nullable = false)
    private boolean ageRestricted;

    @Column(name = "price_note", length = 80)
    private String priceNote;

    @Builder.Default
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 100;
}
