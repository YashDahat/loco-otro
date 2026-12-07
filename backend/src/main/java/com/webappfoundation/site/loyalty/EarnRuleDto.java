package com.webappfoundation.site.loyalty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** One live "ways to earn" rule (earnsCoins rules only). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EarnRuleDto {
    private String eventType;
    private String label;
    private BigDecimal coins;
    private Integer perDayCap;
    private boolean onceOnly;
}
