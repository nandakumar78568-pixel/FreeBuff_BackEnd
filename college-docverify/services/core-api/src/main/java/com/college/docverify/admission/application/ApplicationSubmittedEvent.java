package com.college.docverify.admission.application;

import java.util.UUID;

/** Published after the submission commits. The validation module listens and starts the pipeline. */
public record ApplicationSubmittedEvent(UUID applicationId) {
}
