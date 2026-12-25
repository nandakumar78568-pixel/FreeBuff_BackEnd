package com.college.docverify.documents.api;

import com.college.docverify.documents.application.DocumentContent;
import com.college.docverify.documents.application.DocumentLinks;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public, signed and short-lived document download (no login; used when storage is local). */
@RestController
@RequestMapping("/api/v1/public")
public class PublicDocumentController {

    private final DocumentLinks links;

    public PublicDocumentController(DocumentLinks links) {
        this.links = links;
    }

    @GetMapping("/documents/{documentId}/content")
    public ResponseEntity<byte[]> content(@PathVariable UUID documentId,
            @RequestParam(required = false) Integer version,
            @RequestParam(required = false) Long expires,
            @RequestParam(required = false) String signature) {
        DocumentContent content = links.fetchSigned(documentId, version, expires, signature);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.mime()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(content.bytes());
    }
}
