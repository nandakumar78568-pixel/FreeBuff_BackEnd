package com.college.docverify.identity.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.identity.application.GetCurrentUser;
import com.college.docverify.identity.application.UserView;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final GetCurrentUser getCurrentUser;

    public MeController(GetCurrentUser getCurrentUser) {
        this.getCurrentUser = getCurrentUser;
    }

    @GetMapping
    public UserView me(@AuthenticationPrincipal Jwt jwt) {
        return getCurrentUser.execute(CurrentUser.from(jwt));
    }
}
