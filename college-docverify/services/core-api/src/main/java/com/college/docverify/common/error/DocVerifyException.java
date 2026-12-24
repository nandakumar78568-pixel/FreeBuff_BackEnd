package com.college.docverify.common.error;

import java.util.List;

/**
 * The one exception type that domain and application code throw for expected failures.
 * ApiExceptionHandler turns it into an RFC 9457 problem+json response.
 */
public class DocVerifyException extends RuntimeException {

    public record FieldError(String field, String message) {
    }

    private final ErrorKind kind;
    private final String code;
    private final String title;
    private final List<FieldError> errors;

    private DocVerifyException(ErrorKind kind, String code, String title, String detail, List<FieldError> errors) {
        super(detail);
        this.kind = kind;
        this.code = code;
        this.title = title;
        this.errors = List.copyOf(errors);
    }

    public static DocVerifyException badRequest(String code, String title, String detail) {
        return new DocVerifyException(ErrorKind.BAD_REQUEST, code, title, detail, List.of());
    }

    public static DocVerifyException unauthorized(String code, String title, String detail) {
        return new DocVerifyException(ErrorKind.UNAUTHORIZED, code, title, detail, List.of());
    }

    public static DocVerifyException forbidden(String detail) {
        return new DocVerifyException(ErrorKind.FORBIDDEN, "forbidden", "Not allowed", detail, List.of());
    }

    public static DocVerifyException notFound(String detail) {
        return new DocVerifyException(ErrorKind.NOT_FOUND, "not-found", "Resource not found", detail, List.of());
    }

    public static DocVerifyException conflict(String code, String title, String detail) {
        return new DocVerifyException(ErrorKind.CONFLICT, code, title, detail, List.of());
    }

    public static DocVerifyException preconditionFailed(String detail) {
        return new DocVerifyException(ErrorKind.PRECONDITION_FAILED, "stale-version", "Stale version", detail, List.of());
    }

    public static DocVerifyException preconditionRequired(String detail) {
        return new DocVerifyException(ErrorKind.PRECONDITION_REQUIRED, "if-match-required", "If-Match header required", detail, List.of());
    }

    public static DocVerifyException businessRule(String code, String title, String detail) {
        return new DocVerifyException(ErrorKind.BUSINESS_RULE, code, title, detail, List.of());
    }

    public static DocVerifyException tooManyRequests(String detail) {
        return new DocVerifyException(ErrorKind.TOO_MANY_REQUESTS, "too-many-requests", "Too many requests", detail, List.of());
    }
    public static DocVerifyException payloadTooLarge(String detail) {
        return new DocVerifyException(ErrorKind.PAYLOAD_TOO_LARGE, "file-too-large", "File too large", detail, List.of());
    }

    public static DocVerifyException unsupportedMediaType(String detail) {
        return new DocVerifyException(ErrorKind.UNSUPPORTED_MEDIA_TYPE, "unsupported-file-type", "Unsupported file type", detail, List.of());
    }

    public static DocVerifyException serviceUnavailable(String code, String title, String detail) {
        return new DocVerifyException(ErrorKind.SERVICE_UNAVAILABLE, code, title, detail, List.of());
    }
    /** Returns a copy of this exception that also carries per-field errors. */
    public DocVerifyException withErrors(List<FieldError> fieldErrors) {
        return new DocVerifyException(kind, code, title, getMessage(), fieldErrors);
    }

    public ErrorKind kind() {
        return kind;
    }

    public String code() {
        return code;
    }

    public String title() {
        return title;
    }

    public List<FieldError> errors() {
        return errors;
    }
}
