package com.webappfoundation.site.bar;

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

/** Admin: bar board entries. */
@RestController
@RequestMapping("/api/v1/admin/bar-taps")
public class AdminBarTapController {

    private final BarTapService barTapService;

    public AdminBarTapController(BarTapService barTapService) {
        this.barTapService = barTapService;
    }

    @GetMapping
    public List<BarTap> list() {
        return barTapService.adminList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BarTap create(@RequestBody BarTapRequest req) {
        return barTapService.create(req);
    }

    @PutMapping("/{id}")
    public BarTap update(@PathVariable Long id, @RequestBody BarTapRequest req) {
        return barTapService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        barTapService.delete(id);
    }

    @PostMapping("/bulk-upload")
    public BulkUploadResult bulkUpload(@RequestParam("file") MultipartFile file) {
        return barTapService.bulkImport(file);
    }
}
