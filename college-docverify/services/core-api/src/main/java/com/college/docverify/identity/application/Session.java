package com.college.docverify.identity.application;

import com.college.docverify.common.security.IssuedToken;
import java.time.Duration;

/** What a successful login or renewal returns: a short-lived access token and the refresh token for the cookie. */
public record Session(IssuedToken access, String refreshToken, Duration refreshTtl) {
}