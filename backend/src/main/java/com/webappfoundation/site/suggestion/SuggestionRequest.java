package com.webappfoundation.site.suggestion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Customer "Suggest an idea" payload: text 5-500 chars, category FOOD|DRINK|SERVICE|OTHER. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuggestionRequest {
    private String text;
    private SuggestionCategory category;
}
