package com.college.docverify.common.paging;

import java.util.List;
import java.util.function.Function;

/** A page of results, independent of any persistence framework. */
public record PageResult<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public <R> PageResult<R> map(Function<? super T, ? extends R> mapper) {
        List<R> mapped = items.stream().<R>map(mapper).toList();
        return new PageResult<>(mapped, page, size, totalElements, totalPages);
    }
}
