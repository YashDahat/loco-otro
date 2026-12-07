package com.webappfoundation.site.menu;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public menu (active items only) with veg / tags / day part / price-confirmed flags. */
@RestController
@RequestMapping("/api/v1/menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    public List<MenuItemDto> menu(@RequestParam(value = "workflowCode", required = false) String workflowCode,
                                  @RequestParam(value = "category", required = false) String category) {
        return menuService.publicMenu(workflowCode, category);
    }
}
