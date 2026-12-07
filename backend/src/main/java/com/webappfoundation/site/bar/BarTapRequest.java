package com.webappfoundation.site.bar;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Admin create/update payload for a bar board entry. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BarTapRequest {
    private String name;
    private String style;
    private String note;
    private Boolean available;
    private Integer sortOrder;
}
