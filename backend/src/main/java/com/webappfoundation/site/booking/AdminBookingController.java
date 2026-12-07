package com.webappfoundation.site.booking;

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

/** Admin: seating capacity and blackout dates (ADMIN via /api/v1/admin/**). */
@RestController
@RequestMapping("/api/v1/admin/booking")
public class AdminBookingController {

    private final BookingCapacityService capacityService;
    private final BlackoutService blackoutService;

    public AdminBookingController(BookingCapacityService capacityService, BlackoutService blackoutService) {
        this.capacityService = capacityService;
        this.blackoutService = blackoutService;
    }

    @GetMapping("/capacity")
    public List<BookingCapacity> listCapacity() {
        return capacityService.adminList();
    }

    @PostMapping("/capacity")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingCapacity createCapacity(@RequestBody BookingCapacityRequest req) {
        return capacityService.create(req);
    }

    @PutMapping("/capacity/{id}")
    public BookingCapacity updateCapacity(@PathVariable Long id, @RequestBody BookingCapacityRequest req) {
        return capacityService.update(id, req);
    }

    @DeleteMapping("/capacity/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCapacity(@PathVariable Long id) {
        capacityService.delete(id);
    }

    @PostMapping("/capacity/bulk-upload")
    public BulkUploadResult bulkCapacity(@RequestParam("file") MultipartFile file) {
        return capacityService.bulkImport(file);
    }

    @GetMapping("/blackouts")
    public List<BlackoutDate> listBlackouts() {
        return blackoutService.adminList();
    }

    @PostMapping("/blackouts")
    @ResponseStatus(HttpStatus.CREATED)
    public BlackoutDate createBlackout(@RequestBody BlackoutDateRequest req) {
        return blackoutService.create(req);
    }

    @PutMapping("/blackouts/{id}")
    public BlackoutDate updateBlackout(@PathVariable Long id, @RequestBody BlackoutDateRequest req) {
        return blackoutService.update(id, req);
    }

    @DeleteMapping("/blackouts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBlackout(@PathVariable Long id) {
        blackoutService.delete(id);
    }

    @PostMapping("/blackouts/bulk-upload")
    public BulkUploadResult bulkBlackouts(@RequestParam("file") MultipartFile file) {
        return blackoutService.bulkImport(file);
    }
}
