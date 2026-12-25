package com.college.docverify.documents.application;

import java.time.Instant;
import java.util.UUID;

/** A short-lived download link for one document version. storage is "s3" or "signed". */
public record DocumentLinkView(UUID documentId, int versionNo, String storage, String url, Instant expiresAt) {
}
