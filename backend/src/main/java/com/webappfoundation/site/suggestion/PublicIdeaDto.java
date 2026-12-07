package com.webappfoundation.site.suggestion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Public "ideas we acted on" entry — no customer identity. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicIdeaDto {
    private Long id;
    private String text;
    private SuggestionCategory category;
    private String publicNote;
    private Instant updatedAt;
}
