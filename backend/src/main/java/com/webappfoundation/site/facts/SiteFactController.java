package com.webappfoundation.site.facts;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public site facts for /visit, confirmations and the footer. */
@RestController
@RequestMapping("/api/v1/site-facts")
public class SiteFactController {

    private final SiteFactService siteFactService;

    public SiteFactController(SiteFactService siteFactService) {
        this.siteFactService = siteFactService;
    }

    @GetMapping
    public List<SiteFact> list() {
        return siteFactService.list();
    }
}
