package com.webappfoundation.site.workflow;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** When the order entered a stage. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StageHistoryDto {
    private String stageCode;
    private String stageLabel;
    private Instant enteredAt;
}
