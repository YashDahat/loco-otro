package com.webappfoundation.site.favourite;

import com.webappfoundation.dto.CatalogItemDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** A favourite with its resolved catalog item (null item = no longer available). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FavouriteDto {
    private String itemType;
    private Long itemId;
    private Instant createdAt;
    private CatalogItemDto item;
}
