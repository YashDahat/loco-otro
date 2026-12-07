package com.webappfoundation.site.workflow;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public read of the site's workflows (stage labels, SLAs, cancel/refund rules) for timelines. */
@RestController
@RequestMapping("/api/v1/site-workflows")
public class SiteWorkflowController {

    private final SiteWorkflowInfoService infoService;

    public SiteWorkflowController(SiteWorkflowInfoService infoService) {
        this.infoService = infoService;
    }

    @GetMapping
    public List<SiteWorkflowDto> list() {
        return infoService.siteWorkflows();
    }

    @GetMapping("/{code}")
    public SiteWorkflowDto get(@PathVariable String code) {
        return infoService.workflow(code);
    }
}
