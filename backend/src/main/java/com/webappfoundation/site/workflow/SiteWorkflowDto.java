package com.webappfoundation.site.workflow;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Public read of a workflow: label, staff role and stages in order. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SiteWorkflowDto {
    private String code;
    private String label;
    private String staffRole;
    private List<StageInfoDto> stages;
}
