package com.webappfoundation.site.favourite;

import com.webappfoundation.security.CurrentUser;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Signed-in favourites. */
@RestController
@RequestMapping("/api/v1/favourites")
public class FavouriteController {

    private final FavouriteService favouriteService;

    public FavouriteController(FavouriteService favouriteService) {
        this.favouriteService = favouriteService;
    }

    @GetMapping
    public List<FavouriteDto> list(@CurrentUser Integer userId) {
        return favouriteService.list(SiteValidation.requireUser(userId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FavouriteDto add(@CurrentUser Integer userId, @RequestBody FavouriteRequest req) {
        return favouriteService.add(SiteValidation.requireUser(userId), req);
    }

    @DeleteMapping("/{itemType}/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@CurrentUser Integer userId, @PathVariable String itemType, @PathVariable Long itemId) {
        favouriteService.remove(SiteValidation.requireUser(userId), itemType, itemId);
    }
}
