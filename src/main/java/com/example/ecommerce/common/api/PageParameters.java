package com.example.ecommerce.common.api;

import com.example.ecommerce.common.exception.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

public final class PageParameters {
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private PageParameters() {
    }

    public static Pageable of(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION",
                    "Page must be non-negative and size must be between 1 and " + MAX_SIZE);
        }
        return PageRequest.of(page, size);
    }
}
