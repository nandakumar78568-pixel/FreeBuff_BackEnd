package com.college.docverify.validation.domain;

/** Port to the AI service. The adapter talks HTTP; a failed call never crashes validation. */
public interface AiAnalysisClient {

    AnalysisJobResult submitAnalysis(AnalysisJob job);
}
