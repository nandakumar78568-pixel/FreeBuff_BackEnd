package com.college.docverify.validation.domain;

import java.util.List;

/** One field read from a document, with the page evidence the review screen highlights. */
public record FieldData(String field, String value, Double confidence, Integer page, List<Integer> box) {
}
