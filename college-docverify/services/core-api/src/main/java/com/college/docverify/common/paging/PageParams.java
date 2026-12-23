package com.college.docverify.common.paging;

import com.college.docverify.common.error.DocVerifyException;

/** ?page=0&size=20 with a maximum size of 100. */
public record PageParams(int page, int size) {

    public static final int MAX_SIZE = 100;

    public static PageParams of(int page, int size) {
        if (page < 0) {
            throw DocVerifyException.badRequest("invalid-page", "Invalid page", "page must be 0 or more.");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw DocVerifyException.badRequest("invalid-page-size", "Invalid page size",
                    "size must be between 1 and " + MAX_SIZE + ".");
        }
        return new PageParams(page, size);
    }
}
