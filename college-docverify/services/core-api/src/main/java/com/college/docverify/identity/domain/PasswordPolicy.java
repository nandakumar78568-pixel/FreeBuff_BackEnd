package com.college.docverify.identity.domain;

import com.college.docverify.common.error.DocVerifyException;
import java.nio.charset.StandardCharsets;

/** Rules for staff passwords. 72 bytes is the most bcrypt can use. */
public final class PasswordPolicy {

    private PasswordPolicy() {
    }

    public static void check(String password) {
        if (password == null || password.length() < 12) {
            throw weak("It must have at least 12 characters.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw weak("It must have at most 72 bytes.");
        }
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        if (!letter || !digit) {
            throw weak("It must contain at least one letter and one digit.");
        }
    }

    private static DocVerifyException weak(String detail) {
        return DocVerifyException.businessRule("weak-password", "Password is too weak", detail);
    }
}