package com.tcm.backend.testcase;

import com.tcm.common.enums.Priority;
import com.tcm.common.enums.TestStatus;

/**
 * Dieu kien tim kiem/loc Test Case (SRS 3.5). Moi truong null = khong loc theo truong do.
 *
 * @param keyword    tim trong ma hoac ten (khong phan biet hoa thuong)
 * @param moduleId   module (gom ca module con)
 * @param unassigned true = chi lay Test Case chua phan cong (bo qua assigneeId)
 */
public record TestCaseFilter(
        String keyword,
        Long moduleId,
        Long requirementId,
        Priority priority,
        TestStatus status,
        Long assigneeId,
        Boolean unassigned
) {
    public static TestCaseFilter none() {
        return new TestCaseFilter(null, null, null, null, null, null, null);
    }
}
