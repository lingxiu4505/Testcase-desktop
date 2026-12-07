package com.tcm.backend.testcase;

import com.tcm.common.dto.TestCaseDto;

public final class TestCaseMapper {
    private TestCaseMapper() {
    }

    public static TestCaseDto toDto(TestCase t) {
        return new TestCaseDto(
                t.getId(), t.getCode(), t.getName(),
                t.getRequirement() == null ? null : t.getRequirement().getId(),
                t.getRequirement() == null ? null : t.getRequirement().getCode(),
                t.getModule() == null ? null : t.getModule().getId(),
                t.getPrecondition(), t.getSteps(), t.getTestData(),
                t.getExpectedResult(), t.getActualResult(),
                t.getPriority(), t.getStatus(), t.getType(), t.getTechnique(),
                t.getOrigin(), t.getReviewStatus(),
                t.getAssignee() == null ? null : t.getAssignee().getId());
    }
}
