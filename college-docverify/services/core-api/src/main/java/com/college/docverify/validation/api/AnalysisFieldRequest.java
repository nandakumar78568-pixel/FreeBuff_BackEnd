package com.college.docverify.validation.api;

import java.util.List;

public record AnalysisFieldRequest(String field, String value, Double confidence, Integer page, List<Integer> box) {
}
