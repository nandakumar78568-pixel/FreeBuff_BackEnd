package com.college.docverify.checklist.api;

import com.college.docverify.common.model.DocumentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record PublishChecklistRequest(
        @NotNull UUID categoryId,
        @NotEmpty List<@Valid @NotNull Item> items) {

    public record Item(@NotNull DocumentType documentType, boolean required, @Size(max = 200) String description) {
    }
}