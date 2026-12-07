package com.webappfoundation.site.pickup;

import com.webappfoundation.site.booking.SlotDto;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Public pickup-time reads. */
@RestController
@RequestMapping("/api/v1/pickup")
public class PickupController {

    private final PickupSlotService pickupSlotService;

    public PickupController(PickupSlotService pickupSlotService) {
        this.pickupSlotService = pickupSlotService;
    }

    @GetMapping("/rules")
    public PickupRulesDto rules() {
        return pickupSlotService.rules();
    }

    @GetMapping("/slots")
    public List<SlotDto> slots(@RequestParam(value = "date", required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                               @RequestParam(value = "lunch", defaultValue = "false") boolean lunch) {
        return pickupSlotService.slots(date, lunch);
    }
}
