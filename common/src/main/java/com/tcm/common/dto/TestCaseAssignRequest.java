package com.tcm.common.dto;

import java.util.List;

/** Phan cong (hoac bo phan cong khi assigneeId == null) nhieu Test Case cho 1 Tester (SRS 3.5). */
public record TestCaseAssignRequest(
        List<Long> testCaseIds,
        Long assigneeId
) {
}
