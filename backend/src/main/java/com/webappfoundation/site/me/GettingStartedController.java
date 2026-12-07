package com.webappfoundation.site.me;

import com.webappfoundation.security.CurrentUser;
import com.webappfoundation.site.common.SiteValidation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Signed-in "Get started" checklist and welcome-back pointers. */
@RestController
@RequestMapping("/api/v1/me")
public class GettingStartedController {

    private final GettingStartedService gettingStartedService;

    public GettingStartedController(GettingStartedService gettingStartedService) {
        this.gettingStartedService = gettingStartedService;
    }

    @GetMapping("/getting-started")
    public GettingStartedDto gettingStarted(@CurrentUser Integer userId) {
        return gettingStartedService.forUser(SiteValidation.requireUser(userId));
    }
}
