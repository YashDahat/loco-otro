package com.webappfoundation.site.orders;

import com.webappfoundation.site.booking.Seating;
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

import java.time.Instant;
import java.time.LocalDate;

/**
 * The booking / pickup inputs captured before checkout, stored 1:1 with the foundation order (side table keyed
 * by orderId — the order spine has no metadata seam). table: date+slot+seating+partySize+occasion;
 * brunch: date (Sunday) + seats; pickup: date+slot (pickup time) + teamName.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "site_order_detail")
public class SiteOrderDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false, unique = true)
    private Long orderId;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "workflow_code", nullable = false)
    private String workflowCode;

    @Column(name = "booking_date")
    private LocalDate bookingDate;

    @Column(name = "slot_time", length = 5)
    private String slotTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "seating")
    private Seating seating;

    @Column(name = "party_size")
    private Integer partySize;

    @Column(name = "seat_count")
    private Integer seats;

    @Column(name = "occasion", length = 40)
    private String occasion;

    @Column(name = "guest_name", length = 80)
    private String guestName;

    @Column(name = "contact_phone", length = 20)
    private String phone;

    @Column(name = "team_name", length = 80)
    private String teamName;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "age_confirmed", nullable = false)
    private boolean ageConfirmed;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
