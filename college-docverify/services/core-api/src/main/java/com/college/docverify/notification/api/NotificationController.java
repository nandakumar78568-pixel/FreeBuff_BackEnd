package com.college.docverify.notification.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.notification.application.NotificationQueries;
import com.college.docverify.notification.application.NotificationView;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of recent notifications, for admin and auditor. */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationQueries queries;

    public NotificationController(NotificationQueries queries) {
        this.queries = queries;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public List<NotificationView> recent(@AuthenticationPrincipal Jwt jwt) {
        return queries.recent(CurrentUser.from(jwt));
    }
}
