package com.webappfoundation.site.me;

import com.webappfoundation.model.Order;
import com.webappfoundation.repository.OrderRepository;
import com.webappfoundation.site.common.SiteHours;
import com.webappfoundation.site.favourite.FavouriteRepository;
import com.webappfoundation.site.orders.SiteOrderDetail;
import com.webappfoundation.site.orders.SiteOrderDetailRepository;
import com.webappfoundation.site.suggestion.SuggestionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Derives the "Get started" checklist from the customer's orders, feedback, reviews, ideas and favourites. */
@Service
public class GettingStartedService {

    private static final Set<String> CLOSED = Set.of("CANCELLED", "NO_SHOW", "COMPLETED", "PICKED_UP");

    private final OrderRepository orderRepository;
    private final SiteOrderDetailRepository detailRepository;
    private final SiteFeedbackLookupRepository feedbackRepository;
    private final SiteReviewLookupRepository reviewRepository;
    private final SuggestionRepository suggestionRepository;
    private final FavouriteRepository favouriteRepository;

    public GettingStartedService(OrderRepository orderRepository, SiteOrderDetailRepository detailRepository,
                                 SiteFeedbackLookupRepository feedbackRepository,
                                 SiteReviewLookupRepository reviewRepository,
                                 SuggestionRepository suggestionRepository, FavouriteRepository favouriteRepository) {
        this.orderRepository = orderRepository;
        this.detailRepository = detailRepository;
        this.feedbackRepository = feedbackRepository;
        this.reviewRepository = reviewRepository;
        this.suggestionRepository = suggestionRepository;
        this.favouriteRepository = favouriteRepository;
    }

    public GettingStartedDto forUser(Integer userId) {
        List<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
        boolean table = false;
        boolean brunch = false;
        boolean pickup = false;
        Long lastPickup = null;
        Map<Long, Order> byId = new HashMap<>();
        for (Order o : orders) {
            byId.put(o.getId(), o);
            boolean live = !"CANCELLED".equals(o.getCurrentStageCode());
            if ("table".equals(o.getWorkflowCode()) && live) {
                table = true;
            } else if ("brunch".equals(o.getWorkflowCode()) && live) {
                brunch = true;
            } else if ("pickup".equals(o.getWorkflowCode()) && live) {
                pickup = true;
                if (lastPickup == null) {
                    lastPickup = o.getId();
                }
            }
        }
        boolean feedback = feedbackRepository.existsByUserId(userId);
        boolean reviewed = reviewRepository.existsByUserId(userId);
        boolean suggested = suggestionRepository.existsByUserId(userId);
        boolean favourite = favouriteRepository.existsByUserId(userId);
        boolean[] steps = {table, brunch, pickup, feedback, reviewed, suggested, favourite};
        int done = 0;
        for (boolean s : steps) {
            if (s) {
                done++;
            }
        }
        return GettingStartedDto.builder()
                .triedTable(table).triedBrunch(brunch).triedPickup(pickup)
                .leftFeedback(feedback).reviewedItem(reviewed).madeSuggestion(suggested).addedFavourite(favourite)
                .completed(done).total(steps.length)
                .nextBooking(nextBooking(userId, byId))
                .lastPickupOrderId(lastPickup)
                .build();
    }

    private NextBookingDto nextBooking(Integer userId, Map<Long, Order> orders) {
        LocalDate today = SiteHours.today();
        return detailRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(d -> d.getBookingDate() != null && !d.getBookingDate().isBefore(today))
                .filter(d -> {
                    Order o = orders.get(d.getOrderId());
                    return o != null && !CLOSED.contains(o.getCurrentStageCode())
                            && !"PENDING_PAYMENT".equals(o.getCurrentStageCode());
                })
                .min(Comparator.comparing(SiteOrderDetail::getBookingDate)
                        .thenComparing(d -> d.getSlotTime() == null ? "" : d.getSlotTime()))
                .map(d -> {
                    Order o = orders.get(d.getOrderId());
                    return NextBookingDto.builder().orderId(o.getId()).orderNumber(o.getOrderNumber())
                            .workflowCode(d.getWorkflowCode()).stageCode(o.getCurrentStageCode())
                            .date(d.getBookingDate()).time(d.getSlotTime())
                            .partySize(d.getPartySize()).seats(d.getSeats()).build();
                })
                .orElse(null);
    }
}
