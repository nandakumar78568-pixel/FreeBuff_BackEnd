package com.college.docverify.validation.domain;

/** The answer from the AI service: accepted (202) or not (service down, timeout, not configured). */
public record AnalysisJobResult(boolean accepted, String externalJobId, String detail) {

    public static AnalysisJobResult accepted(String externalJobId) {
        return new AnalysisJobResult(true, externalJobId, null);
    }

    public static AnalysisJobResult rejected(String detail) {
        return new AnalysisJobResult(false, null, detail);
    }
}
