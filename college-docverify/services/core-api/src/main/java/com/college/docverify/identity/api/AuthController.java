package com.college.docverify.identity.api;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.IssuedToken;
import com.college.docverify.identity.application.LoginWithOtp;
import com.college.docverify.identity.application.LoginWithPassword;
import com.college.docverify.identity.application.RequestOtp;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RequestOtp requestOtp;
    private final LoginWithOtp loginWithOtp;
    private final LoginWithPassword loginWithPassword;

    public AuthController(RequestOtp requestOtp, LoginWithOtp loginWithOtp, LoginWithPassword loginWithPassword) {
        this.requestOtp = requestOtp;
        this.loginWithOtp = loginWithOtp;
        this.loginWithPassword = loginWithPassword;
    }

    /** Send a login code to an applicant. Always 202, whether or not the number or email is known. */
    @PostMapping("/otp-requests")
    public ResponseEntity<Void> requestOtp(@Valid @RequestBody OtpRequest body) {
        requestOtp.execute(body.identifier());
        return ResponseEntity.accepted().build();
    }

    /** Log in. Creates a session resource: 201 with an access token. */
    @PostMapping("/session")
    public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest body) {
        IssuedToken token;
        if (body.otp() != null) {
            token = loginWithOtp.execute(body.identifier(), body.otp());
        } else if (body.password() != null) {
            token = loginWithPassword.execute(body.email(), body.password());
        } else {
            throw DocVerifyException.badRequest("invalid-login-request", "Invalid login request",
                    "Send identifier and otp (applicants) or email and password (staff).");
        }
        return ResponseEntity.status(201)
                .cacheControl(CacheControl.noStore())
                .body(TokenResponse.from(token));
    }
}
