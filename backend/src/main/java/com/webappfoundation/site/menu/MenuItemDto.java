package com.webappfoundation.site.menu;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** A menu / booking item = foundation Product + MenuMeta. Add to cart as itemType "PRODUCT", itemId = id. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MenuItemDto {
    private Long id;
    private String itemType;
    private String slug;
    private String name;
    private String description;
    private BigDecimal price;
    private String category;
    private String imageUrl;
    private String workflowCode;
    private boolean active;
    private Boolean veg;
    private List<String> tags;
    private DayPart dayPart;
    private boolean priceConfirmed;
    private boolean lunchSet;
    private boolean ageRestricted;
    private String priceNote;
    private Integer sortOrder;
}
