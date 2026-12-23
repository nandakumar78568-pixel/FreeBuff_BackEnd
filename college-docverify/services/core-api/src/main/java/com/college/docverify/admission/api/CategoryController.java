package com.college.docverify.admission.api;

import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.admission.application.CategoryView;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admission-categories")
public class CategoryController {

    private final ApplicationQueries queries;

    public CategoryController(ApplicationQueries queries) {
        this.queries = queries;
    }

    @GetMapping
    public List<CategoryView> list() {
        return queries.categories();
    }
}
