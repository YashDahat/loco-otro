package com.webappfoundation.site.orders;

import com.webappfoundation.dto.OrderDto;
import com.webappfoundation.site.workflow.StageHistoryDto;
import com.webappfoundation.site.workflow.StageInfoDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * One fetch for the confirmation / order-detail screen: the foundation OrderDto (incl. payment for an online
 * order awaiting payment, cancellable, refundPreview, feedbackSubmitted), the stored details, the workflow's
 * stages and the order's stage history.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SiteOrderViewDto {
    private OrderDto order;
    private SiteOrderDetailDto details;
    private String workflowLabel;
    private List<StageInfoDto> stages;
    private List<StageHistoryDto> history;
}
