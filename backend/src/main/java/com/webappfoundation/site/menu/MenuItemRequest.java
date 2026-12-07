package com.webappfoundation.site.menu;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** Admin create/update payload for a menu item (product fields + menu extras). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MenuItemRequest {
    private String name;
    private String slug;
    private String description;
    private BigDecimal price;
    private String category;
    private String workflowCode;
    private Boolean active;
    private String imageUrl;
    private Boolean veg;
    private List<String> tags;
    private DayPart dayPart;
    private Boolean priceConfirmed;
    private Boolean lunchSet;
    private Boolean ageRestricted;
    private String priceNote;
    private Integer sortOrder;
}
