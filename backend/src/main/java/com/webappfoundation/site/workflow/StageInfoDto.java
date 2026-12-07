package com.webappfoundation.site.workflow;

import com.webappfoundation.model.RefundPolicy;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Customer-safe view of a workflow stage for the progress timeline. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StageInfoDto {
    private String code;
    private String label;
    private int ordinal;
    private boolean initial;
    private boolean onPaidEntry;
    private boolean terminal;
    private boolean cancellable;
    private RefundPolicy refundPolicy;
    private Integer refundPercent;
    private Integer targetMinutes;
}
