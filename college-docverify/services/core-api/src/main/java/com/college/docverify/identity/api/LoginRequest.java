package com.college.docverify.identity.api;

/**
 * Applicants send identifier + otp. Staff send email + password.
 * (Which one is used is decided in AuthController; each field is checked in the use case.)
 */
public record LoginRequest(String identifier, String otp, String email, String password) {
}
