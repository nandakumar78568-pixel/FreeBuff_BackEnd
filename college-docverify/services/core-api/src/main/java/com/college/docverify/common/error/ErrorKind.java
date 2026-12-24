package com.college.docverify.common.error;

/** The kinds of failure the API reports, with the HTTP status each one maps to. */
public enum ErrorKind {
    BAD_REQUEST(400),
    UNAUTHORIZED(401),
    FORBIDDEN(403),
    NOT_FOUND(404),
    CONFLICT(409),               // wrong state for this action
    PRECONDITION_FAILED(412),    // stale version (If-Match)
    PAYLOAD_TOO_LARGE(413),
    UNSUPPORTED_MEDIA_TYPE(415),
    BUSINESS_RULE(422),          // a business rule failed
    PRECONDITION_REQUIRED(428),  // If-Match header missing
    TOO_MANY_REQUESTS(429),
    SERVICE_UNAVAILABLE(503);

    private final int httpStatus;

    ErrorKind(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    public int httpStatus() {
        return httpStatus;
    }
}