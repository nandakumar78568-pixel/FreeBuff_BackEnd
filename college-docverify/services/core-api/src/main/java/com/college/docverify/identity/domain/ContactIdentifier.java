package com.college.docverify.identity.domain;

import com.college.docverify.common.error.DocVerifyException;
import java.util.Locale;
import java.util.regex.Pattern;

/** An email address or mobile number, normalised so the same person always maps to the same account. */
public record ContactIdentifier(String value, boolean email) {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern INDIAN_MOBILE = Pattern.compile("^[6-9][0-9]{9}$");
    private static final Pattern INTERNATIONAL = Pattern.compile("^\\+[0-9]{11,15}$");

    public static ContactIdentifier parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw invalid();
        }
        String trimmed = raw.trim();
        if (trimmed.contains("@")) {
            String address = trimmed.toLowerCase(Locale.ROOT);
            if (address.length() > 254 || !EMAIL.matcher(address).matches()) {
                throw invalid();
            }
            return new ContactIdentifier(address, true);
        }
        String digits = trimmed.replaceAll("[\\s-]", "");
        if (INDIAN_MOBILE.matcher(digits).matches()) {
            return new ContactIdentifier("+91" + digits, false);
        }
        if (INTERNATIONAL.matcher(digits).matches()) {
            return new ContactIdentifier(digits, false);
        }
        throw invalid();
    }

    /** Safe to put in logs and the audit trail. */
    public String masked() {
        if (email) {
            int at = value.indexOf('@');
            return value.charAt(0) + "***" + value.substring(at);
        }
        return "*".repeat(Math.max(0, value.length() - 4)) + value.substring(value.length() - 4);
    }

    private static DocVerifyException invalid() {
        return DocVerifyException.badRequest("invalid-identifier", "Invalid email or mobile number",
                "Enter a valid email address or a 10-digit mobile number.");
    }
}
