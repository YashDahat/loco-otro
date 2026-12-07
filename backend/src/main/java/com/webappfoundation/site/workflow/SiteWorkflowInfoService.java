package com.webappfoundation.site.workflow;

import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.model.OrderStageEvent;
import com.webappfoundation.model.Workflow;
import com.webappfoundation.model.WorkflowStage;
import com.webappfoundation.repository.OrderStageEventRepository;
import com.webappfoundation.repository.WorkflowRepository;
import com.webappfoundation.service.WorkflowService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Read-only stage info + per-order stage history for the customer progress timeline. */
@Service
public class SiteWorkflowInfoService {

    public static final List<String> SITE_WORKFLOWS = List.of("table", "brunch", "pickup");

    private final WorkflowService workflowService;
    private final WorkflowRepository workflowRepository;
    private final OrderStageEventRepository stageEventRepository;

    public SiteWorkflowInfoService(WorkflowService workflowService, WorkflowRepository workflowRepository,
                                   OrderStageEventRepository stageEventRepository) {
        this.workflowService = workflowService;
        this.workflowRepository = workflowRepository;
        this.stageEventRepository = stageEventRepository;
    }

    public List<SiteWorkflowDto> siteWorkflows() {
        List<SiteWorkflowDto> out = new ArrayList<>();
        for (String code : SITE_WORKFLOWS) {
            workflowRepository.findByCode(code).ifPresent(w -> out.add(toDto(w)));
        }
        return out;
    }

    public SiteWorkflowDto workflow(String code) {
        Workflow w = workflowRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow not found: " + code));
        return toDto(w);
    }

    public String label(String code) {
        return workflowRepository.findByCode(code).map(Workflow::getLabel).orElse(code);
    }

    public List<StageInfoDto> stages(String code) {
        List<StageInfoDto> out = new ArrayList<>();
        for (WorkflowStage s : workflowService.stages(code)) {
            out.add(StageInfoDto.builder()
                    .code(s.getCode()).label(s.getLabel()).ordinal(s.getOrdinal())
                    .initial(s.isInitial()).onPaidEntry(s.isOnPaidEntry()).terminal(s.isTerminal())
                    .cancellable(s.isCancellable()).refundPolicy(s.getRefundPolicy())
                    .refundPercent(s.getRefundPercent()).targetMinutes(s.getTargetMinutes())
                    .build());
        }
        return out;
    }

    public List<StageHistoryDto> history(Long orderId, String workflowCode) {
        Map<String, String> labels = new HashMap<>();
        for (WorkflowStage s : workflowService.stages(workflowCode)) {
            labels.put(s.getCode(), s.getLabel());
        }
        List<StageHistoryDto> out = new ArrayList<>();
        for (OrderStageEvent e : stageEventRepository.findByOrderIdOrderByEnteredAtAsc(orderId)) {
            out.add(StageHistoryDto.builder().stageCode(e.getStageCode())
                    .stageLabel(labels.getOrDefault(e.getStageCode(), e.getStageCode()))
                    .enteredAt(e.getEnteredAt()).build());
        }
        return out;
    }

    private SiteWorkflowDto toDto(Workflow w) {
        return SiteWorkflowDto.builder().code(w.getCode()).label(w.getLabel()).staffRole(w.getStaffRole())
                .stages(stages(w.getCode())).build();
    }
}
