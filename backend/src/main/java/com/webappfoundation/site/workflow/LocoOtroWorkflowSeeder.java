package com.webappfoundation.site.workflow;

import com.webappfoundation.connector.builtin.EmailConnector;
import com.webappfoundation.connector.demo.DemoRefundConnector;
import com.webappfoundation.dto.WorkflowDto;
import com.webappfoundation.model.RefundPolicy;
import com.webappfoundation.service.WorkflowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Loco Otro's three order lifecycles, defined through the fenced WorkflowService.defineWorkflow (idempotent:
 * an existing code is never overwritten, so admin edits at /admin/workflow survive restarts).
 * table (HOST) — ₹0 table bookings; brunch (HOST) — paid Sunday Brunch seats; pickup (KITCHEN, default) — menu
 * orders for pickup. Loyalty connectors are auto-bound later by LoyaltyWorkflowBindingInitializer.
 */
@Component
@Order(10)
public class LocoOtroWorkflowSeeder {

    private static final Logger log = LoggerFactory.getLogger(LocoOtroWorkflowSeeder.class);

    private final WorkflowService workflowService;

    public LocoOtroWorkflowSeeder(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(10)
    public void seed() {
        try {
            workflowService.defineWorkflow(tableWorkflow());
            workflowService.defineWorkflow(brunchWorkflow());
            workflowService.defineWorkflow(pickupWorkflow());
        } catch (RuntimeException e) {
            log.error("Loco Otro workflow seeding failed: {}", e.getMessage());
        }
    }

    private WorkflowDto tableWorkflow() {
        return WorkflowDto.builder()
                .code("table").label("Table booking").staffRole("HOST").isDefault(false)
                .stages(List.of(
                        // ₹0 bookings jump straight from PLACED to REQUESTED inside placeOrder, so the
                        // "booking received" emails fire on REQUESTED (an initial stage never fires bindings).
                        stage("PLACED", "Request sent", b -> b.initial(true).cancellable(true)
                                .refundPolicy(RefundPolicy.NONE).refundPercent(0).targetMinutes(5)),
                        stage("REQUESTED", "Request received", b -> b.onPaidEntry(true).cancellable(true)
                                .refundPolicy(RefundPolicy.NONE).refundPercent(0).targetMinutes(20)
                                .bindings(emails(true))),
                        stage("CONFIRMED", "Table confirmed", b -> b.cancellable(true)
                                .refundPolicy(RefundPolicy.NONE).refundPercent(0).targetMinutes(1440)
                                .bindings(emails(false))),
                        stage("SEATED", "You're seated", b -> b.refundPolicy(RefundPolicy.NONE).refundPercent(0)
                                .targetMinutes(150)),
                        stage("COMPLETED", "Thanks for coming", b -> b.terminal(true).refundPolicy(RefundPolicy.NONE)
                                .refundPercent(0).bindings(emails(false))),
                        stage("NO_SHOW", "Missed booking", b -> b.terminal(true).refundPolicy(RefundPolicy.NONE)
                                .refundPercent(0)),
                        stage("CANCELLED", "Cancelled", b -> b.terminal(true).refundPolicy(RefundPolicy.NONE)
                                .refundPercent(0).bindings(emails(true)))))
                .build();
    }

    private WorkflowDto brunchWorkflow() {
        return WorkflowDto.builder()
                .code("brunch").label("Sunday Brunch").staffRole("HOST").isDefault(false)
                .stages(List.of(
                        stage("PENDING_PAYMENT", "Awaiting payment", b -> b.initial(true).cancellable(true)
                                .refundPolicy(RefundPolicy.FULL).refundPercent(100).targetMinutes(30)),
                        stage("BOOKED", "Seats booked", b -> b.onPaidEntry(true).cancellable(true)
                                .refundPolicy(RefundPolicy.FULL).refundPercent(100).targetMinutes(1440)
                                .bindings(emails(true))),
                        stage("TABLE_SET", "Your table is set", b -> b.refundPolicy(RefundPolicy.NONE).refundPercent(0)
                                .targetMinutes(1440).bindings(emails(false))),
                        stage("CHECKED_IN", "Enjoy brunch", b -> b.refundPolicy(RefundPolicy.NONE).refundPercent(0)
                                .targetMinutes(240)),
                        stage("COMPLETED", "Hope you loved it", b -> b.terminal(true).refundPolicy(RefundPolicy.NONE)
                                .refundPercent(0).bindings(emails(false))),
                        stage("CANCELLED", "Cancelled", b -> b.terminal(true).refundPolicy(RefundPolicy.NONE)
                                .refundPercent(0).bindings(cancelWithRefund()))))
                .build();
    }

    private WorkflowDto pickupWorkflow() {
        return WorkflowDto.builder()
                .code("pickup").label("Pickup order").staffRole("KITCHEN").isDefault(true)
                .stages(List.of(
                        stage("PLACED", "Order placed", b -> b.initial(true).cancellable(true)
                                .refundPolicy(RefundPolicy.FULL).refundPercent(100).targetMinutes(15)),
                        stage("ACCEPTED", "Kitchen has it", b -> b.onPaidEntry(true).cancellable(true)
                                .refundPolicy(RefundPolicy.FULL).refundPercent(100).targetMinutes(10)
                                .bindings(emails(true))),
                        stage("PREPARING", "Being plated", b -> b.refundPolicy(RefundPolicy.NONE).refundPercent(0)
                                .targetMinutes(20)),
                        stage("READY", "Ready at the counter", b -> b.refundPolicy(RefundPolicy.NONE).refundPercent(0)
                                .targetMinutes(20).bindings(emails(false))),
                        stage("PICKED_UP", "Picked up, enjoy", b -> b.terminal(true).refundPolicy(RefundPolicy.NONE)
                                .refundPercent(0).bindings(emails(false))),
                        stage("CANCELLED", "Cancelled", b -> b.terminal(true).refundPolicy(RefundPolicy.NONE)
                                .refundPercent(0).bindings(cancelWithRefund()))))
                .build();
    }

    // ── helpers ──

    private static WorkflowDto.StageDto stage(String code, String label,
                                              Consumer<WorkflowDto.StageDto.StageDtoBuilder> customizer) {
        WorkflowDto.StageDto.StageDtoBuilder b = WorkflowDto.StageDto.builder()
                .code(code).label(label).refundPolicy(RefundPolicy.NONE).bindings(new ArrayList<>());
        customizer.accept(b);
        return b.build();
    }

    private static WorkflowDto.BindingDto binding(String connectorId, String actionCode) {
        return WorkflowDto.BindingDto.builder().connectorId(connectorId).actionCode(actionCode).enabled(true).build();
    }

    /** Email the customer, and optionally the store. */
    private static List<WorkflowDto.BindingDto> emails(boolean alsoStore) {
        List<WorkflowDto.BindingDto> list = new ArrayList<>();
        list.add(binding(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER));
        if (alsoStore) {
            list.add(binding(EmailConnector.ID, EmailConnector.EMAIL_STORE));
        }
        return list;
    }

    private static List<WorkflowDto.BindingDto> cancelWithRefund() {
        List<WorkflowDto.BindingDto> list = emails(true);
        list.add(binding(DemoRefundConnector.ID, DemoRefundConnector.REFUND_ISSUE));
        return list;
    }
}
