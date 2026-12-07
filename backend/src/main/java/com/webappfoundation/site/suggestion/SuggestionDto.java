package com.webappfoundation.site.suggestion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Suggestion view (customer's own / admin). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuggestionDto {
    private Long id;
    private Integer userId;
    private String text;
    private SuggestionCategory category;
    private SuggestionStatus status;
    private String publicNote;
    private Instant createdAt;
    private Instant updatedAt;

    public static SuggestionDto from(Suggestion s) {
        return SuggestionDto.builder().id(s.getId()).userId(s.getUserId()).text(s.getText())
                .category(s.getCategory()).status(s.getStatus()).publicNote(s.getPublicNote())
                .createdAt(s.getCreatedAt()).updatedAt(s.getUpdatedAt()).build();
    }
}
