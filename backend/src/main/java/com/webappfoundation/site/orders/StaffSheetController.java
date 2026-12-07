package com.webappfoundation.site.orders;

import com.webappfoundation.site.booking.TableAvailabilityService;
import com.webappfoundation.site.booking.TableDaySheetDto;
import com.webappfoundation.site.brunch.BrunchManifestDto;
import com.webappfoundation.site.brunch.BrunchService;
import com.webappfoundation.site.common.StaffAccess;
import com.webappfoundation.site.pickup.PickupSlotService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Staff (STAFF / ADMIN / SUPER_ADMIN) read-only sheets: today's table covers, the brunch list and the pickup
 * queue, plus the booking details for one order (shown next to the board card). Contains guest contact data —
 * never exposed to customers or logged.
 */
@RestController
@RequestMapping("/api/v1/staff")
public class StaffSheetController {

    private final TableAvailabilityService tableAvailabilityService;
    private final BrunchService brunchService;
    private final PickupSlotService pickupSlotService;
    private final SiteOrderService siteOrderService;

    public StaffSheetController(TableAvailabilityService tableAvailabilityService, BrunchService brunchService,
                                PickupSlotService pickupSlotService, SiteOrderService siteOrderService) {
        this.tableAvailabilityService = tableAvailabilityService;
        this.brunchService = brunchService;
        this.pickupSlotService = pickupSlotService;
        this.siteOrderService = siteOrderService;
    }

    @GetMapping("/booking/day")
    public TableDaySheetDto tableDay(@RequestParam(value = "date", required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        StaffAccess.requireStaff();
        return tableAvailabilityService.daySheet(date);
    }

    @GetMapping("/brunch/manifest")
    public BrunchManifestDto brunchManifest(@RequestParam(value = "date", required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        StaffAccess.requireStaff();
        return brunchService.manifest(date);
    }

    @GetMapping("/pickup/queue")
    public List<StaffOrderRowDto> pickupQueue(@RequestParam(value = "date", required = false)
                                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        StaffAccess.requireStaff();
        return pickupSlotService.queue(date);
    }

    @GetMapping("/site-orders/{orderId}")
    public SiteOrderDetailDto orderDetail(@PathVariable Long orderId) {
        StaffAccess.requireStaff();
        return siteOrderService.staffDetail(orderId);
    }
}
