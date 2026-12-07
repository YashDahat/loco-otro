package com.webappfoundation.site.ops;

import com.webappfoundation.site.bar.BarTap;
import com.webappfoundation.site.bar.BarTapRepository;
import com.webappfoundation.site.booking.BookingCapacity;
import com.webappfoundation.site.booking.BookingCapacityRepository;
import com.webappfoundation.site.booking.Seating;
import com.webappfoundation.site.brunch.BrunchDate;
import com.webappfoundation.site.brunch.BrunchDateRepository;
import com.webappfoundation.site.facts.SiteFact;
import com.webappfoundation.site.facts.SiteFactRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Seeds operational data once (each table only when empty, so admin edits/deletes are never undone):
 * placeholder seating capacity, eight brunch Sundays from 13 Dec 2026, the bar board (Stout, Tepache) and
 * site facts taken from the business's public listings.
 */
@Component
@Order(30)
public class LocoOtroOpsSeeder {

    private static final Logger log = LoggerFactory.getLogger(LocoOtroOpsSeeder.class);

    private final BookingCapacityRepository capacityRepository;
    private final BrunchDateRepository brunchDateRepository;
    private final BarTapRepository barTapRepository;
    private final SiteFactRepository siteFactRepository;

    public LocoOtroOpsSeeder(BookingCapacityRepository capacityRepository, BrunchDateRepository brunchDateRepository,
                             BarTapRepository barTapRepository, SiteFactRepository siteFactRepository) {
        this.capacityRepository = capacityRepository;
        this.brunchDateRepository = brunchDateRepository;
        this.barTapRepository = barTapRepository;
        this.siteFactRepository = siteFactRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(30)
    public void seed() {
        run("capacity", this::seedCapacity);
        run("brunch dates", this::seedBrunchDates);
        run("bar board", this::seedBarBoard);
        run("site facts", this::seedFacts);
    }

    private void run(String what, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException e) {
            log.warn("Loco Otro {} seeding skipped: {}", what, e.getMessage());
        }
    }

    private void seedCapacity() {
        if (capacityRepository.count() > 0) {
            return;
        }
        capacityRepository.save(BookingCapacity.builder().seating(Seating.INDOOR).capacityCovers(60).slotMinutes(30).active(true).build());
        capacityRepository.save(BookingCapacity.builder().seating(Seating.OUTDOOR).capacityCovers(30).slotMinutes(30).active(true).build());
        capacityRepository.save(BookingCapacity.builder().seating(Seating.BAR).capacityCovers(12).slotMinutes(30).active(true).build());
    }

    private void seedBrunchDates() {
        if (brunchDateRepository.count() > 0) {
            return;
        }
        LocalDate first = LocalDate.of(2026, 12, 13); // a Sunday
        for (int i = 0; i < 8; i++) {
            LocalDate d = first.plusWeeks(i);
            if (!brunchDateRepository.existsByBrunchDate(d)) {
                brunchDateRepository.save(BrunchDate.builder().brunchDate(d).seatCap(80)
                        .menuNote("Live music on Sundays").active(true).build());
            }
        }
    }

    private void seedBarBoard() {
        if (barTapRepository.count() > 0) {
            return;
        }
        barTapRepository.save(BarTap.builder().name("Stout").style("Stout").available(true).sortOrder(10).build());
        barTapRepository.save(BarTap.builder().name("Tepache").style("Fermented pineapple drink").available(true)
                .sortOrder(20).build());
    }

    private void seedFacts() {
        if (siteFactRepository.count() > 0) {
            return;
        }
        fact("address", "Address", "Aquila, next to Kirloskar House, Anand Park, Aundh, Pune, Maharashtra 411067", 10);
        fact("arrival_note", "Finding us", "We're on the 1st & 2nd floor.", 20);
        fact("hours_note", "Hours", "Monday and Wednesday to Sunday 8 am – 12 am. Tuesday 12 pm – 12 am.", 30);
        fact("phone", "Phone", "+91 89565 75607", 40);
        fact("whatsapp", "WhatsApp", "https://wa.me/918956575607", 50);
        fact("maps_url", "Directions", "https://www.google.com/maps/place/?q=place_id:ChIJMxgKMCK_wjsRvUtgTVG0c6c", 60);
        fact("dineout_url", "Swiggy Dineout", "https://www.swiggy.com/restaurants/loco-otro-aundh-pune-774096/dineout", 70);
        fact("valet", "Parking", "Valet parking is available.", 80);
        fact("seating", "Seating", "Indoor, outdoor and bar seating.", 90);
        fact("live_music", "Live music", "Live music on Sundays.", 100);
        fact("washroom", "Washroom", "Women's health supplies are stocked in the ladies' washroom.", 110);
        fact("accessibility", "Accessibility", "Our entrance and seating are not wheelchair-accessible. Please call us before you visit and we'll help however we can.", 120);
        fact("amenities", "Good to know", "Wi-Fi, work-friendly, kid-friendly, smoking area.", 130);
    }

    private void fact(String key, String label, String value, int sort) {
        if (!siteFactRepository.existsByFactKey(key)) {
            siteFactRepository.save(SiteFact.builder().factKey(key).label(label).factValue(value).sortOrder(sort).build());
        }
    }
}
