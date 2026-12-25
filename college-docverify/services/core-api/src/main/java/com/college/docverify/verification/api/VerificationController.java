package com.college.docverify.verification.api;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.verification.application.ResolveManualVerification;
import com.college.docverify.verification.application.StartVerification;
import com.college.docverify.verification.application.VerificationQueries;
import com.college.docverify.verification.application.VerificationRequestView;
import com.college.docverify.verification.domain.VerificationStatus;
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

/** Source verification API: start a check, read the result, work the manual queue. */
@RestController
@RequestMapping("/api/v1")
public class VerificationController {

    private final StartVerification startVerification;
    private final VerificationQueries queries;
    private final ResolveManualVerification resolveManual;

    public VerificationController(StartVerification startVerification, VerificationQueries queries,
            ResolveManualVerification resolveManual) {
        this.startVerification = startVerification;
        this.queries = queries;
        this.resolveManual = resolveManual;
    }

    /** Ask the issuing source to verify a document. Background work: 202 with a Location to the request. */
    @PostMapping("/documents/{documentId}/verification-requests")
    @PreAuthorize("hasAnyRole('VERIFIER','ADMISSION_OFFICER')")
    public ResponseEntity<VerificationRequestView> start(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID documentId) {
        VerificationRequestView view = startVerification.execute(CurrentUser.from(jwt), documentId);
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/verification-requests/" + view.id()))
                .body(view);
    }

    @GetMapping("/verification-requests/{id}")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public VerificationRequestView get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return queries.get(CurrentUser.from(jwt), id);
    }

    /** All requests, oldest first. Use status=MANUAL_REVIEW_REQUIRED for the manual confirmation queue. */
    @GetMapping("/verification-requests")
    @PreAuthorize("hasAnyRole('VERIFIER','ADMISSION_OFFICER')")
    public PageResult<VerificationRequestView> search(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return queries.search(CurrentUser.from(jwt), status, page, size);
    }

    /** Close a manual queue item: VERIFIED, MISMATCH_DETECTED or EXPIRED, with a note. */
    @PatchMapping("/verification-requests/{id}")
    @PreAuthorize("hasAnyRole('VERIFIER','ADMISSION_OFFICER')")
    public VerificationRequestView resolve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody ManualResolutionRequest body) {
        VerificationStatus outcome;
        try {
            outcome = VerificationStatus.valueOf(body.status());
        } catch (IllegalArgumentException e) {
            throw DocVerifyException.badRequest("invalid-manual-outcome", "Invalid outcome",
                    "Use VERIFIED, MISMATCH_DETECTED or EXPIRED.");
        }
        if (outcome == VerificationStatus.PENDING || outcome == VerificationStatus.SOURCE_UNAVAILABLE
                || outcome == VerificationStatus.MANUAL_REVIEW_REQUIRED) {
            throw DocVerifyException.badRequest("invalid-manual-outcome", "Invalid outcome",
                    "Use VERIFIED, MISMATCH_DETECTED or EXPIRED.");
        }
        return resolveManual.execute(CurrentUser.from(jwt), id, outcome, body.note());
    }
}
