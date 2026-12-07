package com.tcm.common.dto;

import com.tcm.common.enums.TestRunStatus;

import java.time.LocalDate;
import java.util.List;

public record TestRunDto(
        Long id,
        Long projectId,
        String name,
        String description,
        TestRunStatus status,
        LocalDate startDate,
        LocalDate endDate,
        List<Long> testCaseIds
) {
}
