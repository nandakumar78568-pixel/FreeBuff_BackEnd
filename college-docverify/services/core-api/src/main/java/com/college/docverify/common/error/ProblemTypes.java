package com.college.docverify.common.error;

import java.net.URI;

/** Builds the "type" URI used in RFC 9457 problem+json responses. */
public final class ProblemTypes {
    public static final String BASE = "https://docs.college.example/errors/";

    private ProblemTypes() {
    }

    public static URI uri(String code) {
        return URI.create(BASE + code);
    }
}
