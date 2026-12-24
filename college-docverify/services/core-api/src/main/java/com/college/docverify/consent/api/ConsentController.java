package com.college.docverify.consent.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.consent.application.ConsentQueries;
import com.college.docverify.consent.application.ConsentView;
import com.college.docverify.consent.application.GrantConsent;
import com.college.docverify.consent.application.WithdrawConsent;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/consents")
@PreAuthorize("hasRole('APPLICANT')")
public class ConsentController {

    private final GrantConsent grantConsent;
    private final WithdrawConsent withdrawConsent;
    private final ConsentQueries queries;

    public ConsentController(GrantConsent grantConsent, WithdrawConsent withdrawConsent, ConsentQueries queries) {
        this.grantConsent = grantConsent;
        this.withdrawConsent = withdrawConsent;
        this.queries = queries;
    }

    @PostMapping
    public ResponseEntity<ConsentView> grant(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GrantConsentRequest body) {
        ConsentView view = grantConsent.execute(CurrentUser.from(jwt), body.purpose());
        return ResponseEntity.created(URI.create("/api/v1/consents/" + view.id())).body(view);
    }

    @GetMapping
    public List<ConsentView> list(@AuthenticationPrincipal Jwt jwt) {
        return queries.list(CurrentUser.from(jwt));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        withdrawConsent.execute(CurrentUser.from(jwt), id);
        return ResponseEntity.noContent().build();
    }
}