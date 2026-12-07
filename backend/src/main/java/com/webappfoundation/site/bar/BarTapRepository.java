package com.webappfoundation.site.bar;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BarTapRepository extends JpaRepository<BarTap, Long> {

    List<BarTap> findByAvailableTrueOrderBySortOrderAscNameAsc();

    List<BarTap> findAllByOrderBySortOrderAscNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
