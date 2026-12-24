package com.college.docverify.identity.api;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.identity.application.EndSession;
import com.college.docverify.identity.application.LoginWithOtp;
import com.college.docverify.identity.application.LoginWithPassword;
import com.college.docverify.identity.application.RenewSession;
import com.college.docverify.identity.application.RequestOtp;
import com.college.docverify.identity.application.Session;
import com.college.docverify.identity.application.SetUpTotp;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "refresh_token";

    private final RequestOtp requestOtp;
    private final LoginWithOtp loginWithOtp;
    private final LoginWithPassword loginWithPassword;
    private final RenewSession renewSession;
    private final EndSession endSession;
    private final SetUpTotp setUpTotp;
    private final boolean secureCookie;

    public AuthController(RequestOtp requestOtp, LoginWithOtp loginWithOtp, LoginWithPassword loginWithPassword,
            RenewSession renewSession, EndSession endSession, SetUpTotp setUpTotp,
            @Value("${docverify.security.refresh-cookie-secure:false}") boolean secureCookie) {
        this.requestOtp = requestOtp;
        this.loginWithOtp = loginWithOtp;
        this.loginWithPassword = loginWithPassword;
        this.renewSession = renewSession;
        this.endSession = endSession;
        this.setUpTotp = setUpTotp;
        this.secureCookie = secureCookie;
    }

    /** Send a login code to an applicant. Always 202, whether or not the number or email is known. */
    @PostMapping("/otp-requests")
    public ResponseEntity<Void> requestOtp(@Valid @RequestBody OtpRequest body) {
        requestOtp.execute(body.identifier());
        return ResponseEntity.accepted().build();
    }

    /** Log in. Creates a session: 201 with an access token, and the refresh token in an HttpOnly cookie. */
    @PostMapping("/session")
    public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest body) {
        Session session;
        if (body.otp() != null) {
            session = loginWithOtp.execute(body.identifier(), body.otp());
        } else if (body.password() != null) {
            session = loginWithPassword.execute(body.email(), body.password(), body.totp());
        } else {
            throw DocVerifyException.badRequest("invalid-login-request", "Invalid login request",
                    "Send identifier and otp (applicants) or email, password and totp (staff).");
        }
        return sessionResponse(ResponseEntity.status(201), session);
    }

    /** Renew: the browser sends the refresh cookie. Returns a new access token and a rotated cookie. */
    @PutMapping("/session")
    public ResponseEntity<TokenResponse> renew(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        return sessionResponse(ResponseEntity.ok(), renewSession.execute(refreshToken));
    }

    /** Log out: closes this login and clears the cookie. */
    @DeleteMapping("/session")
    public ResponseEntity<Void> logout(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        endSession.execute(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    /** Step 1 of authenticator setup (staff): returns the secret and the otpauth link to show as a QR code. */
    @PostMapping("/totp-setups")
    public ResponseEntity<SetUpTotp.Setup> startTotpSetup(@Valid @RequestBody TotpSetupRequest body) {
        return ResponseEntity.status(201).cacheControl(CacheControl.noStore())
                .body(setUpTotp.begin(body.email(), body.password()));
    }

    /** Step 2: the first code from the app switches the authenticator on. */
    @PostMapping("/totp-confirmations")
    public ResponseEntity<Void> confirmTotpSetup(@Valid @RequestBody TotpConfirmRequest body) {
        setUpTotp.confirm(body.email(), body.password(), body.code());
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<TokenResponse> sessionResponse(ResponseEntity.BodyBuilder builder, Session session) {
        return builder
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie(session.refreshToken(), session.refreshTtl()).toString())
                .body(TokenResponse.from(session.access()));
    }

    /** HttpOnly (scripts cannot read it), SameSite=Strict, and only sent to /api/v1/auth. */
    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
    }
}