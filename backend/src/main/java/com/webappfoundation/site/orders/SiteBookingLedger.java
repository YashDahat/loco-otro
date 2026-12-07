package com.webappfoundation.site.orders;

import com.webappfoundation.model.Order;
import com.webappfoundation.repository.OrderRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads the live (not cancelled / no-show) bookings for a workflow on a date by joining the detail side table
 * to the foundation orders. Used for table covers, brunch seats sold and the staff day sheets.
 */
@Component
public class SiteBookingLedger {

    /** Stages that no longer hold a seat. */
    public static final Set<String> RELEASED_STAGES = Set.of("CANCELLED", "NO_SHOW");

    private final SiteOrderDetailRepository detailRepository;
    private final OrderRepository orderRepository;

    public SiteBookingLedger(SiteOrderDetailRepository detailRepository, OrderRepository orderRepository) {
        this.detailRepository = detailRepository;
        this.orderRepository = orderRepository;
    }

    /** A detail row together with its order. */
    public record Entry(SiteOrderDetail detail, Order order) {
    }

    public List<Entry> live(String workflowCode, LocalDate date) {
        return entries(workflowCode, date, false);
    }

    public List<Entry> all(String workflowCode, LocalDate date) {
        return entries(workflowCode, date, true);
    }

    private List<Entry> entries(String workflowCode, LocalDate date, boolean includeReleased) {
        List<SiteOrderDetail> details = detailRepository.findByWorkflowCodeAndBookingDate(workflowCode, date);
        if (details.isEmpty()) {
            return List.of();
        }
        List<Long> ids = details.stream().map(SiteOrderDetail::getOrderId).toList();
        Map<Long, Order> orders = new HashMap<>();
        for (Order o : orderRepository.findAllById(ids)) {
            orders.put(o.getId(), o);
        }
        List<Entry> out = new ArrayList<>();
        for (SiteOrderDetail d : details) {
            Order o = orders.get(d.getOrderId());
            if (o == null) {
                continue;
            }
            if (!includeReleased && RELEASED_STAGES.contains(o.getCurrentStageCode())) {
                continue;
            }
            out.add(new Entry(d, o));
        }
        return out;
    }
}
