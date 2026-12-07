package com.webappfoundation.site.facts;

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

/** Owner-editable site fact (hours note, arrival note, valet, washroom, accessibility, contact links…). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "site_fact")
public class SiteFact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fact_key", nullable = false, unique = true, length = 60)
    private String factKey;

    @Column(name = "fact_label", length = 80)
    private String label;

    @Column(name = "fact_value", nullable = false, length = 1000)
    private String factValue;

    @Builder.Default
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 100;
}
