package com.college.docverify.documents.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class FileKindTest {

    @Test
    void recognisesPdfJpegAndPngBySignature() {
        assertThat(FileKind.detect("%PDF-1.7\n...".getBytes(StandardCharsets.ISO_8859_1))).contains(FileKind.PDF);
        assertThat(FileKind.detect(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0})).contains(FileKind.JPEG);
        assertThat(FileKind.detect(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0})).contains(FileKind.PNG);
    }

    @Test
    void unknownOrTooShortContentIsNotRecognised() {
        assertThat(FileKind.detect("hello world".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(FileKind.detect(new byte[] {'%', 'P'})).isEmpty();
        assertThat(FileKind.detect(new byte[0])).isEmpty();
        assertThat(FileKind.detect(null)).isEmpty();
    }

    @Test
    void renamedExecutableIsNotAPdf() {
        assertThat(FileKind.detect("MZ\u0090\u0000".getBytes(StandardCharsets.ISO_8859_1))).isEmpty();
    }

    @Test
    void encryptedPdfIsDetected() {
        byte[] encrypted = "%PDF-1.7\ntrailer\n<< /Root 1 0 R /Encrypt 5 0 R >>".getBytes(StandardCharsets.ISO_8859_1);
        byte[] plain = "%PDF-1.7\ntrailer\n<< /Root 1 0 R >>".getBytes(StandardCharsets.ISO_8859_1);
        assertThat(FileKind.looksEncrypted(encrypted)).isTrue();
        assertThat(FileKind.looksEncrypted(plain)).isFalse();
    }
}