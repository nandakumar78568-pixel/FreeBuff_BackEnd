package com.college.docverify.identity.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.identity.application.IssueServiceToken;
import com.college.docverify.identity.application.ServiceTokenView;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin-only: issue a service token for the AI service. The answer is not cached or stored. */
@RestController
@RequestMapping("/api/v1/service-tokens")
public class ServiceTokenController {

    private final IssueServiceToken issueServiceToken;

    public ServiceTokenController(IssueServiceToken issueServiceToken) {
        this.issueServiceToken = issueServiceToken;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ServiceTokenView> create(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(201)
                .cacheControl(CacheControl.noStore())
                .body(issueServiceToken.execute(CurrentUser.from(jwt)));
    }
}
