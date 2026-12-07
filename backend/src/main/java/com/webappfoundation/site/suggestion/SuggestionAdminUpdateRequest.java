package com.webappfoundation.site.suggestion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Admin update: status, category, and the public note shown on "ideas we acted on" (all optional). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuggestionAdminUpdateRequest {
    private SuggestionStatus status;
    private SuggestionCategory category;
    private String publicNote;
}
