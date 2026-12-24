package com.college.docverify.documents.domain;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/** The file types we accept, recognised by their real signature (first bytes), never by the file name. */
public enum FileKind {
    PDF("application/pdf"),
    JPEG("image/jpeg"),
    PNG("image/png");

    private static final byte[] PDF_MAGIC = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

    private final String mime;

    FileKind(String mime) {
        this.mime = mime;
    }

    public String mime() {
        return mime;
    }

    public static Optional<FileKind> detect(byte[] content) {
        if (content == null) {
            return Optional.empty();
        }
        if (startsWith(content, PDF_MAGIC)) {
            return Optional.of(PDF);
        }
        if (startsWith(content, JPEG_MAGIC)) {
            return Optional.of(JPEG);
        }
        if (startsWith(content, PNG_MAGIC)) {
            return Optional.of(PNG);
        }
        return Optional.empty();
    }

    /**
     * Heuristic: an encrypted PDF carries an /Encrypt entry in its trailer. A password-protected file cannot be read
     * by OCR, so it is rejected at upload.
     */
    public static boolean looksEncrypted(byte[] pdf) {
        return new String(pdf, StandardCharsets.ISO_8859_1).contains("/Encrypt");
    }

    private static boolean startsWith(byte[] content, byte[] magic) {
        return content.length >= magic.length && Arrays.equals(content, 0, magic.length, magic, 0, magic.length);
    }
}