package com.tcm.common.dto;

import com.tcm.common.enums.ProjectStatus;

import java.time.LocalDate;

public record ProjectDto(
        Long id,
        String code,
        String name,
        String description,
        ProjectStatus status,
        LocalDate startDate,
        LocalDate endDate
) {
}
