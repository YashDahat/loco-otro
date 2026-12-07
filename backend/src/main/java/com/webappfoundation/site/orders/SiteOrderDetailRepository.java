package com.webappfoundation.site.orders;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SiteOrderDetailRepository extends JpaRepository<SiteOrderDetail, Long> {

    Optional<SiteOrderDetail> findByOrderId(Long orderId);

    List<SiteOrderDetail> findByUserIdOrderByCreatedAtDesc(Integer userId);

    List<SiteOrderDetail> findByWorkflowCodeAndBookingDate(String workflowCode, LocalDate bookingDate);
}
