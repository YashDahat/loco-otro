package com.webappfoundation.site.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Covers that can be booked per 30-minute slot for a seating area. {@code dayOfWeek} (1 = Monday … 7 = Sunday)
 * overrides the all-days row (null) for that weekday. Seeded values are placeholders for the owner to confirm.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "site_booking_capacity")
public class BookingCapacity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "seating", nullable = false)
    private Seating seating;

    @Column(name = "capacity_covers", nullable = false)
    private Integer capacityCovers;

    @Builder.Default
    @Column(name = "slot_minutes", nullable = false)
    private Integer slotMinutes = 30;

    @Column(name = "day_of_week")
    private Integer dayOfWeek;

    @Builder.Default
    @Column(name = "active", nullable = false)
    private boolean active = true;
}
