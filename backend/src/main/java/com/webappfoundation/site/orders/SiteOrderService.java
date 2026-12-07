package com.webappfoundation.site.orders;

import com.webappfoundation.dto.CartLineInput;
import com.webappfoundation.dto.OrderDto;
import com.webappfoundation.dto.PlaceOrderRequest;
import com.webappfoundation.model.FulfillmentType;
import com.webappfoundation.model.PaymentMode;
import com.webappfoundation.model.Product;
import com.webappfoundation.repository.ProductRepository;
import com.webappfoundation.service.OrderService;
import com.webappfoundation.site.booking.TableAvailabilityService;
import com.webappfoundation.site.brunch.BrunchService;
import com.webappfoundation.site.common.SiteHours;
import com.webappfoundation.site.common.SiteValidation;
import com.webappfoundation.site.menu.MenuMeta;
import com.webappfoundation.site.menu.MenuService;
import com.webappfoundation.site.pickup.PickupSlotService;
import com.webappfoundation.site.workflow.SiteWorkflowInfoService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Places table bookings, brunch bookings and pickup orders through the fenced OrderService and stores their
 * details (date, slot, seating, party size, contact, notes) in the site_order_detail side table, all in one
 * transaction. Capacity checks + placement run under a lock so two guests can't take the last covers/seats.
 */
@Service
public class SiteOrderService {

    public static final String TABLE = "table";
    public static final String BRUNCH = "brunch";
    public static final String PICKUP = "pickup";
    public static final String TABLE_GROUP_SLUG = "table-group";

    private static final DateTimeFormatter ICS_UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final DateTimeFormatter ICS_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderService orderService;
    private final ProductRepository productRepository;
    private final MenuService menuService;
    private final SiteOrderDetailRepository detailRepository;
    private final TableAvailabilityService tableAvailabilityService;
    private final BrunchService brunchService;
    private final PickupSlotService pickupSlotService;
    private final SiteWorkflowInfoService workflowInfoService;
    private final TransactionTemplate transactionTemplate;
    private final ReentrantLock capacityLock = new ReentrantLock();

    public SiteOrderService(OrderService orderService, ProductRepository productRepository, MenuService menuService,
                            SiteOrderDetailRepository detailRepository,
                            TableAvailabilityService tableAvailabilityService, BrunchService brunchService,
                            PickupSlotService pickupSlotService, SiteWorkflowInfoService workflowInfoService,
                            PlatformTransactionManager transactionManager) {
        this.orderService = orderService;
        this.productRepository = productRepository;
        this.menuService = menuService;
        this.detailRepository = detailRepository;
        this.tableAvailabilityService = tableAvailabilityService;
        this.brunchService = brunchService;
        this.pickupSlotService = pickupSlotService;
        this.workflowInfoService = workflowInfoService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    // ── Place ──

    public SiteOrderViewDto place(Integer userId, SitePlaceOrderRequest req) {
        if (req == null || req.getItems() == null || req.getItems().isEmpty()) {
            throw SiteValidation.bad("Your cart is empty");
        }
        if (req.getDetails() == null) {
            throw SiteValidation.bad("Booking details are required");
        }
        Map<Long, Product> products = loadProducts(req.getItems());
        String workflow = workflowOf(products);
        Map<Long, MenuMeta> meta = menuService.metaFor(products.keySet());
        SiteOrderDetailsInput in = req.getDetails();

        SiteOrderDetail detail = SiteOrderDetail.builder()
                .userId(userId)
                .workflowCode(workflow)
                .guestName(SiteValidation.requireText(in.getName(), "Name", 80))
                .phone(SiteValidation.normalizeMobile(in.getPhone()))
                .notes(SiteValidation.optionalText(in.getNotes(), "Notes", 300))
                .createdAt(Instant.now())
                .build();

        PlaceOrderRequest.PlaceOrderRequestBuilder order = PlaceOrderRequest.builder()
                .items(req.getItems())
                .branchId(req.getBranchId())
                .fulfillmentType(FulfillmentType.SELF_PICKUP)
                .addressId(null);

        Runnable capacityCheck;
        switch (workflow) {
            case TABLE -> {
                prepareTable(req.getItems(), products, in, detail);
                order.paymentMode(PaymentMode.ONLINE).connectorSelections(null);
                capacityCheck = () -> tableAvailabilityService.assertBookable(detail.getBookingDate(),
                        detail.getSlotTime(), detail.getSeating(), detail.getPartySize());
            }
            case BRUNCH -> {
                prepareBrunch(req.getItems(), meta, in, detail);
                order.paymentMode(PaymentMode.ONLINE).connectorSelections(req.getConnectorSelections());
                capacityCheck = () -> brunchService.assertBookable(detail.getBookingDate(), detail.getSeats());
            }
            default -> {
                preparePickup(req.getItems(), meta, in, detail);
                order.paymentMode(req.getPaymentMode() == null ? PaymentMode.ONLINE : req.getPaymentMode())
                        .connectorSelections(req.getConnectorSelections());
                capacityCheck = () -> { };
            }
        }

        PlaceOrderRequest placeRequest = order.build();
        capacityLock.lock();
        try {
            OrderDto placed = transactionTemplate.execute(status -> {
                capacityCheck.run();
                OrderDto dto = orderService.placeOrder(userId, placeRequest);
                detail.setOrderId(dto.getId());
                detailRepository.save(detail);
                return dto;
            });
            return view(placed, detail);
        } finally {
            capacityLock.unlock();
        }
    }

    private Map<Long, Product> loadProducts(List<CartLineInput> items) {
        Set<Long> ids = new LinkedHashSet<>();
        for (CartLineInput line : items) {
            if (line == null || line.getItemId() == null || !"PRODUCT".equalsIgnoreCase(line.getItemType())) {
                throw SiteValidation.bad("Only menu items and booking passes can be ordered here");
            }
            if (line.getQuantity() <= 0) {
                throw SiteValidation.bad("Quantity must be positive");
            }
            ids.add(line.getItemId());
        }
        Map<Long, Product> out = new HashMap<>();
        for (Product p : productRepository.findByIdIn(ids)) {
            out.put(p.getId(), p);
        }
        for (Long id : ids) {
            Product p = out.get(id);
            if (p == null || !p.isActive()) {
                throw SiteValidation.bad("An item in your cart is no longer available");
            }
        }
        return out;
    }

    private String workflowOf(Map<Long, Product> products) {
        Set<String> codes = new LinkedHashSet<>();
        for (Product p : products.values()) {
            codes.add(p.getWorkflowCode() == null ? "" : p.getWorkflowCode().toLowerCase(Locale.ROOT));
        }
        if (codes.size() > 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bookings, brunch and pickup orders are checked out separately — please place them one at a time");
        }
        String code = codes.iterator().next();
        if (!TABLE.equals(code) && !BRUNCH.equals(code) && !PICKUP.equals(code)) {
            throw SiteValidation.bad("These items can't be ordered here");
        }
        return code;
    }

    private void prepareTable(List<CartLineInput> items, Map<Long, Product> products, SiteOrderDetailsInput in,
                              SiteOrderDetail detail) {
        if (items.size() != 1 || items.get(0).getQuantity() != 1) {
            throw SiteValidation.bad("Book one table at a time");
        }
        Product table = products.get(items.get(0).getItemId());
        boolean group = TABLE_GROUP_SLUG.equals(table.getSlug());
        int min = group ? TableAvailabilityService.GROUP_MIN : TableAvailabilityService.STANDARD_MIN;
        int max = group ? TableAvailabilityService.GROUP_MAX : TableAvailabilityService.STANDARD_MAX;
        Integer party = in.getPartySize();
        if (party == null || party < min || party > max) {
            throw SiteValidation.bad(group
                    ? "Group tables are for 9 to 30 guests"
                    : "Tables are for 1 to 8 guests — choose a group table for 9 or more");
        }
        String occasion = in.getOccasion() == null || in.getOccasion().isBlank() ? "none"
                : in.getOccasion().trim().toLowerCase(Locale.ROOT);
        if (!TableAvailabilityService.OCCASIONS.contains(occasion)) {
            throw SiteValidation.bad("Pick an occasion from the list");
        }
        LocalTime t = SiteHours.parseTime(in.getTime());
        detail.setBookingDate(in.getDate());
        detail.setSlotTime(t == null ? in.getTime() : SiteHours.format(t));
        detail.setSeating(in.getSeating());
        detail.setPartySize(party);
        detail.setOccasion(occasion);
        // validate shape + capacity early for a fast, friendly error (re-checked under the lock)
        tableAvailabilityService.assertBookable(detail.getBookingDate(), detail.getSlotTime(), detail.getSeating(), party);
    }

    private void prepareBrunch(List<CartLineInput> items, Map<Long, MenuMeta> meta, SiteOrderDetailsInput in,
                               SiteOrderDetail detail) {
        int seats = 0;
        boolean needsAge = false;
        for (CartLineInput line : items) {
            seats += line.getQuantity();
            MenuMeta m = meta.get(line.getItemId());
            if (m != null && m.isAgeRestricted()) {
                needsAge = true;
            }
        }
        if (needsAge && !Boolean.TRUE.equals(in.getAgeConfirmed())) {
            throw SiteValidation.bad("Please confirm every guest on the beer/wine package is 25 or older");
        }
        detail.setBookingDate(in.getDate());
        detail.setSeats(seats);
        detail.setAgeConfirmed(Boolean.TRUE.equals(in.getAgeConfirmed()));
        brunchService.assertBookable(in.getDate(), seats);
    }

    private void preparePickup(List<CartLineInput> items, Map<Long, MenuMeta> meta, SiteOrderDetailsInput in,
                               SiteOrderDetail detail) {
        boolean lunch = false;
        for (CartLineInput line : items) {
            MenuMeta m = meta.get(line.getItemId());
            if (m != null && m.isLunchSet()) {
                lunch = true;
            }
            if (line.getQuantity() > 50) {
                throw SiteValidation.bad("For more than 50 of one item, please call us");
            }
        }
        LocalDate date = in.getDate() == null ? SiteHours.today() : in.getDate();
        pickupSlotService.assertPickup(date, in.getTime(), lunch);
        detail.setBookingDate(date);
        detail.setSlotTime(SiteHours.format(SiteHours.parseTime(in.getTime())));
        detail.setTeamName(SiteValidation.optionalText(in.getTeamName(), "Team name", 80));
    }

    // ── Reads ──

    public SiteOrderViewDto get(Integer userId, Long orderId) {
        OrderDto order = orderService.get(userId, orderId); // ownership-checked (403 / 404)
        SiteOrderDetail detail = detailRepository.findByOrderId(orderId).orElse(null);
        return view(order, detail);
    }

    public List<SiteOrderDetailDto> myDetails(Integer userId) {
        return detailRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(SiteOrderDetailDto::from).toList();
    }

    public SiteOrderDetailDto staffDetail(Long orderId) {
        return detailRepository.findByOrderId(orderId).map(SiteOrderDetailDto::from)
                .orElseThrow(() -> new com.webappfoundation.exception.ResourceNotFoundException(
                        "No booking details for order " + orderId));
    }

    private SiteOrderViewDto view(OrderDto order, SiteOrderDetail detail) {
        String wf = order.getWorkflowCode();
        return SiteOrderViewDto.builder()
                .order(order)
                .details(SiteOrderDetailDto.from(detail))
                .workflowLabel(workflowInfoService.label(wf))
                .stages(workflowInfoService.stages(wf))
                .history(workflowInfoService.history(order.getId(), wf))
                .build();
    }

    /** An .ics calendar entry for the customer's booking / pickup (owner only). */
    public String calendar(Integer userId, Long orderId) {
        OrderDto order = orderService.get(userId, orderId);
        SiteOrderDetail d = detailRepository.findByOrderId(orderId)
                .orElseThrow(() -> new com.webappfoundation.exception.ResourceNotFoundException(
                        "No booking details for order " + orderId));
        if (d.getBookingDate() == null) {
            throw SiteValidation.bad("This order has no date");
        }
        String summary;
        String timing;
        String nowStamp = LocalDateTime.now(ZoneOffset.UTC).format(ICS_UTC);
        if (BRUNCH.equals(d.getWorkflowCode())) {
            summary = "Sunday Brunch at Loco Otro (" + d.getSeats() + " seat" + (d.getSeats() != null && d.getSeats() == 1 ? "" : "s") + ")";
            timing = "DTSTART;VALUE=DATE:" + d.getBookingDate().format(ICS_DATE) + "\r\n"
                    + "DTEND;VALUE=DATE:" + d.getBookingDate().plusDays(1).format(ICS_DATE) + "\r\n";
        } else {
            LocalTime t = SiteHours.parseTime(d.getSlotTime());
            if (t == null) {
                throw SiteValidation.bad("This order has no time");
            }
            LocalDateTime start = d.getBookingDate().atTime(t);
            int minutes = TABLE.equals(d.getWorkflowCode()) ? 120 : 15;
            summary = TABLE.equals(d.getWorkflowCode())
                    ? "Table for " + d.getPartySize() + " at Loco Otro"
                    : "Pickup at Loco Otro (" + order.getOrderNumber() + ")";
            timing = "DTSTART:" + toUtc(start) + "\r\n" + "DTEND:" + toUtc(start.plusMinutes(minutes)) + "\r\n";
        }
        return "BEGIN:VCALENDAR\r\n"
                + "VERSION:2.0\r\n"
                + "PRODID:-//Loco Otro//Bookings//EN\r\n"
                + "BEGIN:VEVENT\r\n"
                + "UID:" + order.getOrderNumber() + "@locootro\r\n"
                + "DTSTAMP:" + nowStamp + "\r\n"
                + timing
                + "SUMMARY:" + summary + "\r\n"
                + "LOCATION:Loco Otro\\, Aquila\\, next to Kirloskar House\\, Anand Park\\, Aundh\\, Pune 411067 (1st & 2nd floor)\r\n"
                + "DESCRIPTION:Booking " + order.getOrderNumber() + ". Call +91 89565 75607 if your plans change.\r\n"
                + "END:VEVENT\r\n"
                + "END:VCALENDAR\r\n";
    }

    private static String toUtc(LocalDateTime local) {
        return local.atZone(SiteHours.ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime().format(ICS_UTC);
    }

    /** Helper for tests/other features: workflow codes that hold a seat/booking date. */
    public static List<String> bookingWorkflows() {
        return new ArrayList<>(List.of(TABLE, BRUNCH, PICKUP));
    }
}
