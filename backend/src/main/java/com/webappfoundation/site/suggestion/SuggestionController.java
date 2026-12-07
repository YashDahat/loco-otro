package com.webappfoundation.site.suggestion;

import com.webappfoundation.security.CurrentUser;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** "Suggest an idea": submit + my ideas (signed-in), ideas we acted on (public). */
@RestController
@RequestMapping("/api/v1/suggestions")
public class SuggestionController {

    private final SuggestionService suggestionService;

    public SuggestionController(SuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SuggestionSubmitResultDto submit(@CurrentUser Integer userId, @RequestBody SuggestionRequest req) {
        return suggestionService.submit(SiteValidation.requireUser(userId), req);
    }

    @GetMapping("/mine")
    public List<SuggestionDto> mine(@CurrentUser Integer userId) {
        return suggestionService.mine(SiteValidation.requireUser(userId));
    }

    @GetMapping("/done")
    public List<PublicIdeaDto> done() {
        return suggestionService.actedOn();
    }
}
