package com.college.docverify.documents.application;

import java.util.List;

/** One field value sent by the AI service. */
public record ExtractedValue(String field, String value, Double confidence, Integer page, List<Integer> box) {
}
