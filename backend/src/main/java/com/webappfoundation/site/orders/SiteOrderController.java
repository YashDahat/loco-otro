package com.webappfoundation.site.orders;

import com.webappfoundation.security.CurrentUser;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Customer entry point for table bookings, Sunday Brunch and pickup orders (signed-in). Places through the
 * foundation order spine and stores the booking details. Cancel / feedback stay on /api/v1/orders/{id}/...
 */
@RestController
@RequestMapping("/api/v1/site-orders")
public class SiteOrderController {

    private final SiteOrderService siteOrderService;

    public SiteOrderController(SiteOrderService siteOrderService) {
        this.siteOrderService = siteOrderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SiteOrderViewDto place(@CurrentUser Integer userId, @RequestBody SitePlaceOrderRequest request) {
        return siteOrderService.place(SiteValidation.requireUser(userId), request);
    }

    @GetMapping("/details/mine")
    public List<SiteOrderDetailDto> myDetails(@CurrentUser Integer userId) {
        return siteOrderService.myDetails(SiteValidation.requireUser(userId));
    }

    @GetMapping("/{orderId}")
    public SiteOrderViewDto get(@CurrentUser Integer userId, @PathVariable Long orderId) {
        return siteOrderService.get(SiteValidation.requireUser(userId), orderId);
    }

    @GetMapping("/{orderId}/calendar.ics")
    public ResponseEntity<String> calendar(@CurrentUser Integer userId, @PathVariable Long orderId) {
        String ics = siteOrderService.calendar(SiteValidation.requireUser(userId), orderId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"loco-otro-booking.ics\"")
                .contentType(MediaType.parseMediaType("text/calendar; charset=utf-8"))
                .body(ics);
    }
}
