package com.webappfoundation.site.bar;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public "What's pouring" board. */
@RestController
@RequestMapping("/api/v1/bar-board")
public class BarBoardController {

    private final BarTapService barTapService;

    public BarBoardController(BarTapService barTapService) {
        this.barTapService = barTapService;
    }

    @GetMapping
    public List<BarTap> board() {
        return barTapService.publicBoard();
    }
}
