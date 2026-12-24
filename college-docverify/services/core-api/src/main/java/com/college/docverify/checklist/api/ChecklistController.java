package com.college.docverify.checklist.api;

import com.college.docverify.checklist.application.ChecklistQueries;
import com.college.docverify.checklist.application.ChecklistView;
import com.college.docverify.checklist.application.PublishChecklistVersion;
import com.college.docverify.common.security.CurrentUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/checklists")
public class ChecklistController {

    private final ChecklistQueries queries;
    private final PublishChecklistVersion publish;

    public ChecklistController(ChecklistQueries queries, PublishChecklistVersion publish) {
        this.queries = queries;
        this.publish = publish;
    }

    /** The active checklist of a category: what the applicant must upload. */
    @GetMapping
    public ChecklistView active(@RequestParam UUID categoryId) {
        return queries.activeFor(categoryId);
    }

    @GetMapping("/{id}")
    public ChecklistView get(@PathVariable UUID id) {
        return queries.get(id);
    }

    /** Checklists are versioned and immutable, so "update" means publishing a new version. */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ChecklistView> publish(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PublishChecklistRequest body) {
        ChecklistView view = publish.execute(CurrentUser.from(jwt), body.categoryId(),
                body.items().stream()
                        .map(i -> new PublishChecklistVersion.ItemSpec(i.documentType(), i.required(), i.description()))
                        .toList());
        return ResponseEntity.created(URI.create("/api/v1/checklists/" + view.id())).body(view);
    }
}