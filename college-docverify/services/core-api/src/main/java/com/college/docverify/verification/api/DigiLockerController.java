package com.college.docverify.verification.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.verification.application.CompleteDigiLockerLink;
import com.college.docverify.verification.application.DigiLockerLinkView;
import com.college.docverify.verification.application.StartDigiLockerLink;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * DigiLocker consent flow for applicants: start a link (authenticated) and receive the
 * DigiLocker redirect back on the public callback. The callback has no bearer token because the
 * browser comes from DigiLocker; the one-time state value authorizes it.
 */
@RestController
@RequestMapping("/api/v1/digilocker")
public class DigiLockerController {

    private final StartDigiLockerLink startLink;
    private final CompleteDigiLockerLink completeLink;

    public DigiLockerController(StartDigiLockerLink startLink, CompleteDigiLockerLink completeLink) {
        this.startLink = startLink;
        this.completeLink = completeLink;
    }

    /** Returns the DigiLocker consent URL. Open it in a browser to approve document access. */
    @PostMapping("/links")
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<DigiLockerLinkView> start(@AuthenticationPrincipal Jwt jwt) {
        DigiLockerLinkView view = startLink.execute(CurrentUser.from(jwt));
        return ResponseEntity.created(URI.create("/api/v1/digilocker/links/" + view.id())).body(view);
    }

    /** DigiLocker redirects the applicant's browser here with code and state (or error). Produces a small HTML page. */
    @GetMapping(value = "/callback", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> callback(@RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error) {
        CompleteDigiLockerLink.Outcome outcome = completeLink.execute(state, code, error);
        String title = outcome.ok() ? "DigiLocker linked" : "DigiLocker link failed";
        String html = "<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\"><title>" + title
                + "</title></head><body><h1>" + title + "</h1><p>" + outcome.message() + "</p></body></html>";
        return ResponseEntity.status(outcome.ok() ? 200 : 400)
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }
}
