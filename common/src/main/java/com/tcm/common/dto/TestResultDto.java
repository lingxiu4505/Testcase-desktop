package com.tcm.common.dto;

import com.tcm.common.enums.TestStatus;

import java.time.Instant;
import java.util.List;

public record TestResultDto(
        Long id,
        Long testRunId,
        Long testCaseId,
        Long testerId,
        TestStatus status,
        String actualResult,
        String note,
        Instant executedAt,
        List<Long> attachmentIds
) {
}
