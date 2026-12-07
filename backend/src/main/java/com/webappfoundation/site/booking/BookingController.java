package com.webappfoundation.site.booking;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Public table-booking reads for the /book page. */
@RestController
@RequestMapping("/api/v1/booking")
public class BookingController {

    private final TableAvailabilityService availabilityService;

    public BookingController(TableAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping("/rules")
    public BookingRulesDto rules() {
        return availabilityService.rules();
    }

    @GetMapping("/slots")
    public List<SlotDto> slots(@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                               @RequestParam("seating") Seating seating,
                               @RequestParam(value = "partySize", defaultValue = "2") int partySize) {
        return availabilityService.slots(date, seating, partySize);
    }
}
