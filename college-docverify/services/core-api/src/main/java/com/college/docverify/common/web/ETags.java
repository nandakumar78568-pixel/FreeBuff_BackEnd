package com.college.docverify.common.web;

import com.college.docverify.common.error.DocVerifyException;

/** Reads the record version out of an If-Match header (the ETag is the entity version). */
public final class ETags {

    private ETags() {
    }

    public static long parseVersion(String ifMatch) {
        if (ifMatch == null || ifMatch.isBlank()) {
            throw DocVerifyException.preconditionRequired(
                    "Send the version you last read in the If-Match header (use the ETag of your last GET).");
        }
        String value = ifMatch.trim();
        if (value.startsWith("W/")) {
            value = value.substring(2);
        }
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw DocVerifyException.badRequest("invalid-if-match", "Invalid If-Match header",
                    "If-Match must contain the version number from an ETag.");
        }
    }
}
