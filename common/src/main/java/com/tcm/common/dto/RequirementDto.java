package com.tcm.common.dto;

import com.tcm.common.enums.RequirementSource;

public record RequirementDto(
        Long id,
        Long projectId,
        Long moduleId,
        String code,
        String title,
        String content,
        RequirementSource source,
        int linkedTestCaseCount
) {
}
