package com.webappfoundation.site.brunch;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public Sunday Brunch reads for the /brunch page. */
@RestController
@RequestMapping("/api/v1/brunch")
public class BrunchController {

    private final BrunchService brunchService;

    public BrunchController(BrunchService brunchService) {
        this.brunchService = brunchService;
    }

    @GetMapping("/dates")
    public List<BrunchDateDto> dates() {
        return brunchService.publicDates();
    }
}
