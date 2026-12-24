package com.college.docverify.documents.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.college.docverify.common.model.DocumentType;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DocumentTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

    @Test
    void newDocumentWaitsForVerification() {
        Document document = Document.create(UUID.randomUUID(), DocumentType.PHOTO, NOW);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.VERIFICATION_PENDING);
        assertThat(document.nextVersionNo()).isEqualTo(1);
    }

    @Test
    void aNewVersionBecomesCurrentAndIsVerifiedAgain() {
        Document document = Document.create(UUID.randomUUID(), DocumentType.TRANSFER_CERTIFICATE, NOW);
        document.versionAdded(1, NOW);
        document.versionAdded(2, NOW.plusSeconds(60));
        assertThat(document.getCurrentVersionNo()).isEqualTo(2);
        assertThat(document.nextVersionNo()).isEqualTo(3);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.VERIFICATION_PENDING);
    }

    @Test
    void photoAndSignatureMustBeImages() {
        assertThat(DocumentType.PHOTO.pdfAllowed()).isFalse();
        assertThat(DocumentType.SIGNATURE.pdfAllowed()).isFalse();
        assertThat(DocumentType.TWELFTH_MARKSHEET.pdfAllowed()).isTrue();
    }
}