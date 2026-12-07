package com.webappfoundation.site.facts;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Admin create/update payload for a site fact. key: lowercase letters, digits, underscore. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SiteFactRequest {
    private String key;
    private String label;
    private String value;
    private Integer sortOrder;
}
