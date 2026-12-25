package com.college.docverify.validation.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.validation.application.PublishRule;
import com.college.docverify.validation.application.RuleQueries;
import com.college.docverify.validation.application.RuleView;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin-managed, versioned rules. Rules are data: changing one does not need a deploy. */
@RestController
@RequestMapping("/api/v1/rules")
public class RuleController {

    private final RuleQueries queries;
    private final PublishRule publish;

    public RuleController(RuleQueries queries, PublishRule publish) {
        this.queries = queries;
        this.publish = publish;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public List<RuleView> list(@AuthenticationPrincipal Jwt jwt) {
        return queries.list(CurrentUser.from(jwt));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RuleView> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PublishRuleRequest body) {
        RuleView view = publish.create(CurrentUser.from(jwt), body.code(), body.name(), body.type(),
                body.params(), body.severity());
        return ResponseEntity.created(URI.create("/api/v1/rules/" + view.code())).body(view);
    }

    /** PUT publishes a new version of an existing rule code. The old version stays in the table, inactive. */
    @PutMapping("/{code}")
    @PreAuthorize("hasRole('ADMIN')")
    public RuleView replace(@AuthenticationPrincipal Jwt jwt, @PathVariable String code,
            @Valid @RequestBody PublishRuleRequest body) {
        return publish.replace(CurrentUser.from(jwt), code, body.name(), body.type(), body.params(),
                body.severity());
    }
}
