package com.tcm.common.api;

import java.time.Instant;
import java.util.List;

/** Dinh dang loi thong nhat tra ve cho desktop (NFR07). */
public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        List<String> details
) {
}
