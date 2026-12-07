package com.webappfoundation.site.brunch;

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

/** Admin: brunch Sundays (seat caps, notes, active). */
@RestController
@RequestMapping("/api/v1/admin/brunch/dates")
public class AdminBrunchController {

    private final BrunchService brunchService;

    public AdminBrunchController(BrunchService brunchService) {
        this.brunchService = brunchService;
    }

    @GetMapping
    public List<BrunchDateDto> list() {
        return brunchService.adminList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BrunchDateDto create(@RequestBody BrunchDateRequest req) {
        return brunchService.create(req);
    }

    @PutMapping("/{id}")
    public BrunchDateDto update(@PathVariable Long id, @RequestBody BrunchDateRequest req) {
        return brunchService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        brunchService.delete(id);
    }

    @PostMapping("/bulk-upload")
    public BulkUploadResult bulkUpload(@RequestParam("file") MultipartFile file) {
        return brunchService.bulkImport(file);
    }
}
