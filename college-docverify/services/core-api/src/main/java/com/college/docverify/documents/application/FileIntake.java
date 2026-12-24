package com.college.docverify.documents.application;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import com.college.docverify.documents.domain.FileKind;
import com.college.docverify.documents.domain.MalwareScanner;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Pipeline step 1 and 2 (section 4): allowed type, size limit, real file signature, no password, malware scan. */
@Component
class FileIntake {

    private static final Logger log = LoggerFactory.getLogger(FileIntake.class);

    record Checked(FileKind kind, String sha256) {
    }

    private final MalwareScanner scanner;
    private final long maxSizeBytes;

    FileIntake(MalwareScanner scanner, @Value("${docverify.documents.max-size-bytes:5242880}") long maxSizeBytes) {
        this.scanner = scanner;
        this.maxSizeBytes = maxSizeBytes;
    }

    Checked check(DocumentType type, byte[] content) {
        if (content == null || content.length == 0) {
            throw DocVerifyException.badRequest("empty-file", "Empty file", "The uploaded file is empty.");
        }
        if (content.length > maxSizeBytes) {
            throw DocVerifyException.payloadTooLarge("A file can be at most " + (maxSizeBytes / 1024 / 1024) + " MB.");
        }
        FileKind kind = FileKind.detect(content).orElseThrow(
                () -> DocVerifyException.unsupportedMediaType("Only PDF, JPG and PNG files are accepted."));
        if (kind == FileKind.PDF && !type.pdfAllowed()) {
            throw DocVerifyException.unsupportedMediaType(type + " must be a JPG or PNG image.");
        }
        if (kind == FileKind.PDF && FileKind.looksEncrypted(content)) {
            throw DocVerifyException.businessRule("password-protected-file", "Password-protected file",
                    "Remove the password from the PDF and upload it again.");
        }
        MalwareScanner.ScanResult scan = scanner.scan(content);
        if (!scan.clean()) {
            log.warn("Upload rejected by malware scan: {}", scan.detail());
            throw DocVerifyException.businessRule("malware-detected", "File rejected",
                    "The file did not pass the security scan.");
        }
        return new Checked(kind, sha256(content));
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}