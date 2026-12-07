package com.webappfoundation.site.suggestion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Result of submitting an idea: the saved suggestion and the coins actually credited (0 if capped / no rule). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuggestionSubmitResultDto {
    private SuggestionDto suggestion;
    private BigDecimal coinsEarned;
}
