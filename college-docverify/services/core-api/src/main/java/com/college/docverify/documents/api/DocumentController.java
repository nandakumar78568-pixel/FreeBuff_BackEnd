package com.college.docverify.documents.api;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.documents.application.DeleteDocument;
import com.college.docverify.documents.application.DocumentContent;
import com.college.docverify.documents.application.DocumentLinkView;
import com.college.docverify.documents.application.DocumentLinks;
import com.college.docverify.documents.application.DocumentQueries;
import com.college.docverify.documents.application.DocumentView;
import com.college.docverify.documents.application.ReplaceDocument;
import com.college.docverify.documents.application.UploadDocument;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class DocumentController {

    private final UploadDocument uploadDocument;
    private final ReplaceDocument replaceDocument;
    private final DeleteDocument deleteDocument;
    private final DocumentQueries queries;
    private final DocumentLinks links;

    public DocumentController(UploadDocument uploadDocument, ReplaceDocument replaceDocument,
            DeleteDocument deleteDocument, DocumentQueries queries, DocumentLinks links) {
        this.uploadDocument = uploadDocument;
        this.replaceDocument = replaceDocument;
        this.deleteDocument = deleteDocument;
        this.queries = queries;
        this.links = links;
    }

    /** multipart/form-data with two parts: "type" (for example PHOTO) and "file". */
    @PostMapping(path = "/applications/{applicationId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<DocumentView> upload(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId,
            @RequestParam("type") DocumentType type, @RequestParam("file") MultipartFile file) throws IOException {
        DocumentView view = uploadDocument.execute(CurrentUser.from(jwt), applicationId, type, file.getBytes());
        return ResponseEntity.created(URI.create("/api/v1/documents/" + view.id())).body(view);
    }

    @GetMapping("/applications/{applicationId}/documents")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public List<DocumentView> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId) {
        return queries.listForApplication(CurrentUser.from(jwt), applicationId);
    }

    @GetMapping("/documents/{id}")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public DocumentView get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return queries.get(CurrentUser.from(jwt), id);
    }

    @DeleteMapping("/documents/{id}")
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        deleteDocument.execute(CurrentUser.from(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/documents/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<DocumentView> replace(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) throws IOException {
        DocumentView view = replaceDocument.execute(CurrentUser.from(jwt), id, file.getBytes());
        return ResponseEntity.created(URI.create("/api/v1/documents/" + view.id())).body(view);
    }

    /**
     * The file itself. Every call is written to the audit trail. For a short-lived direct link
     * (S3 presigned URL or signed API URL) use POST /documents/{id}/download-links.
     */
    @GetMapping("/documents/{id}/content")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public ResponseEntity<byte[]> content(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam(required = false) Integer version) {
        DocumentContent content = queries.content(CurrentUser.from(jwt), id, version);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.mime()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(content.bytes());
    }

    /** Creates a short-lived download link (default: current version; TTL from docverify.storage.link-ttl-seconds). */
    @PostMapping("/documents/{id}/download-links")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public ResponseEntity<DocumentLinkView> downloadLink(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam(required = false) Integer version) {
        DocumentLinkView view = links.create(CurrentUser.from(jwt), id, version);
        return ResponseEntity.status(HttpStatus.CREATED).body(view);
    }
}
