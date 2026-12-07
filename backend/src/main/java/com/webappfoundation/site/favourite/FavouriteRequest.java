package com.webappfoundation.site.favourite;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Add a favourite: itemType (e.g. "PRODUCT") + itemId. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FavouriteRequest {
    private String itemType;
    private Long itemId;
}
