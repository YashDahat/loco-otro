package com.webappfoundation.site.favourite;

import com.webappfoundation.catalog.CatalogService;
import com.webappfoundation.dto.CatalogItemDto;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Customer favourites over the polymorphic catalog. */
@Service
public class FavouriteService {

    private final FavouriteRepository repository;
    private final CatalogService catalogService;

    public FavouriteService(FavouriteRepository repository, CatalogService catalogService) {
        this.repository = repository;
        this.catalogService = catalogService;
    }

    public List<FavouriteDto> list(Integer userId) {
        List<Favourite> favs = repository.findByUserIdOrderByCreatedAtDesc(userId);
        List<CatalogService.ItemRef> refs = new ArrayList<>();
        for (Favourite f : favs) {
            refs.add(new CatalogService.ItemRef(f.getItemType(), f.getItemId()));
        }
        Map<String, CatalogItemDto> items = new HashMap<>();
        if (!refs.isEmpty()) {
            for (CatalogItemDto d : catalogService.resolveMixed(refs)) {
                items.put(d.getItemType() + ":" + d.getItemId(), d);
            }
        }
        return favs.stream().map(f -> FavouriteDto.builder().itemType(f.getItemType()).itemId(f.getItemId())
                .createdAt(f.getCreatedAt()).item(items.get(f.getItemType() + ":" + f.getItemId())).build()).toList();
    }

    @Transactional
    public FavouriteDto add(Integer userId, FavouriteRequest req) {
        if (req == null || req.getItemType() == null || req.getItemType().isBlank() || req.getItemId() == null) {
            throw SiteValidation.bad("itemType and itemId are required");
        }
        String type = req.getItemType().trim().toUpperCase(Locale.ROOT);
        CatalogItemDto item = catalogService.resolveOne(type, req.getItemId());
        if (item == null) {
            throw SiteValidation.bad("That item isn't available");
        }
        Favourite fav = repository.findByUserIdAndItemTypeAndItemId(userId, type, req.getItemId())
                .orElseGet(() -> repository.save(Favourite.builder().userId(userId).itemType(type)
                        .itemId(req.getItemId()).createdAt(Instant.now()).build()));
        return FavouriteDto.builder().itemType(fav.getItemType()).itemId(fav.getItemId())
                .createdAt(fav.getCreatedAt()).item(item).build();
    }

    @Transactional
    public void remove(Integer userId, String itemType, Long itemId) {
        String type = itemType == null ? "" : itemType.trim().toUpperCase(Locale.ROOT);
        repository.findByUserIdAndItemTypeAndItemId(userId, type, itemId).ifPresent(repository::delete);
    }
}
