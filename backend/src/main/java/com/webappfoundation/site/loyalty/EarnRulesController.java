package com.webappfoundation.site.loyalty;

import com.webappfoundation.dto.LoyaltyEventRuleDto;
import com.webappfoundation.model.LoyaltyEventType;
import com.webappfoundation.service.LoyaltyConfigService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * Public, read-only "ways to earn" built from the live loyalty rules (earnsCoins only) — never hard-coded
 * numbers. Lives outside /api/v1/loyalty/** because SecurityConfig requires sign-in there.
 */
@RestController
@RequestMapping("/api/v1/earn-rules")
public class EarnRulesController {

    private final LoyaltyConfigService loyaltyConfigService;

    public EarnRulesController(LoyaltyConfigService loyaltyConfigService) {
        this.loyaltyConfigService = loyaltyConfigService;
    }

    @GetMapping
    public List<EarnRuleDto> rules() {
        List<EarnRuleDto> out = new ArrayList<>();
        for (LoyaltyEventRuleDto r : loyaltyConfigService.listEventRules()) {
            if (!r.isEarnsCoins() || r.getEventType() == null || r.getEventType() == LoyaltyEventType.PURCHASE) {
                continue;
            }
            out.add(EarnRuleDto.builder()
                    .eventType(r.getEventType().name())
                    .label(label(r.getEventType()))
                    .coins(r.getPoints())
                    .perDayCap(r.getPerDayCap())
                    .onceOnly(r.isOnceOnly())
                    .build());
        }
        return out;
    }

    private static String label(LoyaltyEventType type) {
        return switch (type) {
            case REVIEW -> "Rate a dish you've tried";
            case REVIEW_MEDIA -> "Add a photo to your review";
            case FEEDBACK -> "Tell us how your visit or order went";
            case SUGGESTION -> "Suggest an idea";
            case REFERRAL_SIGNUP -> "A friend joins with your link";
            case REFERRAL_PURCHASE -> "A friend you referred places their first order";
            case SIGNUP -> "Join Loco Otro";
            case PROFILE_COMPLETE -> "Complete your profile";
            case NOTIF_OPT_IN -> "Turn on updates";
            case SHARE_CLICK -> "Share with a friend";
            default -> type.name().charAt(0) + type.name().substring(1).toLowerCase().replace('_', ' ');
        };
    }
}
