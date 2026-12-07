package com.webappfoundation.site.bar;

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

/** "What's pouring" bar board entry (information only — nothing here is sold online). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "site_bar_tap")
public class BarTap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tap_name", nullable = false, length = 80)
    private String name;

    @Column(name = "style", length = 80)
    private String style;

    @Column(name = "note", length = 200)
    private String note;

    @Builder.Default
    @Column(name = "available", nullable = false)
    private boolean available = true;

    @Builder.Default
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 100;
}
