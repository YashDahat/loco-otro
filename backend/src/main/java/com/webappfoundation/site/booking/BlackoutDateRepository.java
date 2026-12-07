package com.webappfoundation.site.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface BlackoutDateRepository extends JpaRepository<BlackoutDate, Long> {

    List<BlackoutDate> findByBlackoutDate(LocalDate blackoutDate);

    List<BlackoutDate> findByBlackoutDateGreaterThanEqualOrderByBlackoutDateAsc(LocalDate from);

    List<BlackoutDate> findAllByOrderByBlackoutDateAsc();
}
