package com.college.docverify.identity.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.identity.application.ChangePassword;
import com.college.docverify.identity.application.GetCurrentUser;
import com.college.docverify.identity.application.UserView;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final GetCurrentUser getCurrentUser;
    private final ChangePassword changePassword;

    public MeController(GetCurrentUser getCurrentUser, ChangePassword changePassword) {
        this.getCurrentUser = getCurrentUser;
        this.changePassword = changePassword;
    }

    @GetMapping
    public UserView me(@AuthenticationPrincipal Jwt jwt) {
        return getCurrentUser.execute(CurrentUser.from(jwt));
    }

    @PostMapping("/password-changes")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest body) {
        changePassword.execute(CurrentUser.from(jwt), body.currentPassword(), body.newPassword());
        return ResponseEntity.noContent().build();
    }
}