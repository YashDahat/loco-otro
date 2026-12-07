package com.webappfoundation.site.brunch;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** A Sunday Brunch date with its seat cap (placeholder 80 until the owner confirms). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "site_brunch_date")
public class BrunchDate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "brunch_date", nullable = false, unique = true)
    private LocalDate brunchDate;

    @Builder.Default
    @Column(name = "seat_cap", nullable = false)
    private Integer seatCap = 80;

    @Column(name = "menu_note", length = 300)
    private String menuNote;

    @Builder.Default
    @Column(name = "active", nullable = false)
    private boolean active = true;
}
