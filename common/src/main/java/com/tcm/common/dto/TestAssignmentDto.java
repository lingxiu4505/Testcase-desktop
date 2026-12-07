package com.tcm.common.dto;

import com.tcm.common.enums.AssignmentStatus;

import java.time.LocalDate;

/**
 * Nhiem vu kiem thu phan cong cho thanh vien du an (SRS 3.2).
 * moduleName, assigneeName chi dung de hien thi (backend tu dien, bo qua khi gui len).
 */
public record TestAssignmentDto(
        Long id,
        Long projectId,
        Long moduleId,
        String moduleName,
        Long assigneeId,
        String assigneeName,
        String title,
        String description,
        LocalDate dueDate,
        AssignmentStatus status
) {
}
