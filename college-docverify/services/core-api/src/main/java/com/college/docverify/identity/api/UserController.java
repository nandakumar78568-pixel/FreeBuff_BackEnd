package com.college.docverify.identity.api;

import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.application.CreateStaffUser;
import com.college.docverify.identity.application.ResetTotp;
import com.college.docverify.identity.application.UpdateUser;
import com.college.docverify.identity.application.UserAdminView;
import com.college.docverify.identity.application.UserQueries;
import com.college.docverify.identity.domain.UserStatus;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admin only: manage staff accounts. */
@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final CreateStaffUser createStaffUser;
    private final UpdateUser updateUser;
    private final ResetTotp resetTotp;
    private final UserQueries queries;

    public UserController(CreateStaffUser createStaffUser, UpdateUser updateUser, ResetTotp resetTotp,
            UserQueries queries) {
        this.createStaffUser = createStaffUser;
        this.updateUser = updateUser;
        this.resetTotp = resetTotp;
        this.queries = queries;
    }

    @PostMapping
    public ResponseEntity<UserAdminView> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateUserRequest body) {
        UserAdminView view = createStaffUser.execute(CurrentUser.from(jwt), body.name(), body.email(), body.role(), body.password());
        return ResponseEntity.created(URI.create("/api/v1/users/" + view.id())).body(view);
    }

    @GetMapping
    public PageResult<UserAdminView> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queries.list(CurrentUser.from(jwt), role, status, PageParams.of(page, size));
    }

    @GetMapping("/{id}")
    public UserAdminView get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return queries.get(CurrentUser.from(jwt), id);
    }

    @PatchMapping("/{id}")
    public UserAdminView update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest body) {
        return updateUser.execute(CurrentUser.from(jwt), id, body.name(), body.role(), body.status());
    }

    @PostMapping("/{id}/totp-resets")
    public ResponseEntity<Void> resetTotp(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        resetTotp.execute(CurrentUser.from(jwt), id);
        return ResponseEntity.noContent().build();
    }
}