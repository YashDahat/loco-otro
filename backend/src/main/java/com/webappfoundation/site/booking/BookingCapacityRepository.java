package com.webappfoundation.site.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingCapacityRepository extends JpaRepository<BookingCapacity, Long> {

    List<BookingCapacity> findBySeatingAndActiveTrue(Seating seating);

    List<BookingCapacity> findByActiveTrue();
}
