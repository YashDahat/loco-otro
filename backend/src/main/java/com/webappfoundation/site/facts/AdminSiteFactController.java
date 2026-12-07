package com.webappfoundation.site.facts;

import com.webappfoundation.dto.BulkUploadResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Admin: site facts. */
@RestController
@RequestMapping("/api/v1/admin/site-facts")
public class AdminSiteFactController {

    private final SiteFactService siteFactService;

    public AdminSiteFactController(SiteFactService siteFactService) {
        this.siteFactService = siteFactService;
    }

    @GetMapping
    public List<SiteFact> list() {
        return siteFactService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SiteFact create(@RequestBody SiteFactRequest req) {
        return siteFactService.create(req);
    }

    @PutMapping("/{id}")
    public SiteFact update(@PathVariable Long id, @RequestBody SiteFactRequest req) {
        return siteFactService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        siteFactService.delete(id);
    }

    @PostMapping("/bulk-upload")
    public BulkUploadResult bulkUpload(@RequestParam("file") MultipartFile file) {
        return siteFactService.bulkImport(file);
    }
}
