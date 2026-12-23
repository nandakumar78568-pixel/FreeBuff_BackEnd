package com.college.docverify.admission.api;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Every field is optional: only the ones you send are changed. */
public record UpdateApplicationRequest(
        @Size(min = 1, max = 120) String applicantName,
        @Past LocalDate dateOfBirth,
        @Size(min = 1, max = 120) String parentName) {
}
