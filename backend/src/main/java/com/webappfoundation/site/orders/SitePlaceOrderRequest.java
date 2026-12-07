package com.webappfoundation.site.orders;

import com.webappfoundation.dto.CartLineInput;
import com.webappfoundation.model.PaymentMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Place a table booking, brunch booking or pickup order through the foundation order spine together with its
 * details. Lines are the same CartLineInput the foundation takes (no prices). Fulfilment is always
 * SELF_PICKUP (no address). connectorSelections carries "loyalty.coins" / "loyalty.discount" (ignored for
 * ₹0 table bookings).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SitePlaceOrderRequest {
    private List<CartLineInput> items;
    private Long branchId;
    private PaymentMode paymentMode;
    private Map<String, String> connectorSelections;
    private SiteOrderDetailsInput details;
}
