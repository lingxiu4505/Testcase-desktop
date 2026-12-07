package com.tcm.common.dto;

import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.TestCaseOrigin;
import com.tcm.common.enums.TestCaseType;
import com.tcm.common.enums.TestStatus;
import com.tcm.common.enums.TestTechnique;

/** Cac truong du lieu Test Case theo bang SRS 3.4. */
public record TestCaseDto(
        Long id,
        String code,            // Test Case ID
        String name,            // Test Case Name
        Long requirementId,     // Requirement ID
        String requirementCode,
        Long moduleId,
        String precondition,
        String steps,           // Test Steps
        String testData,
        String expectedResult,
        String actualResult,    // ket qua thuc thi gan nhat
        Priority priority,
        TestStatus status,      // trang thai thuc thi gan nhat
        TestCaseType type,
        TestTechnique technique,
        TestCaseOrigin origin,
        ReviewStatus reviewStatus,
        Long assigneeId
) {
}
