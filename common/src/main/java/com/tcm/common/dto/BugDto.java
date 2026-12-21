package com.tcm.common.dto;

import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.Severity;

import java.util.List;

public record BugDto(
        Long id,
        Long projectId,
        String code,
        String title,
        String description,
        String stepsToReproduce,
        Severity severity,
        Priority priority,
        BugStatus status,
        Long testCaseId,
        Long testResultId,
        Long reporterId,
        Long assigneeId,
        List<Long> attachmentIds,
        List<AttachmentDto> attachments
) {

    /** Giu tuong thich voi code cu (chua co danh sach minh chung day du). */
    public BugDto(Long id, Long projectId, String code, String title, String description, String stepsToReproduce,
                  Severity severity, Priority priority, BugStatus status, Long testCaseId, Long testResultId,
                  Long reporterId, Long assigneeId, List<Long> attachmentIds) {
        this(id, projectId, code, title, description, stepsToReproduce, severity, priority, status, testCaseId,
                testResultId, reporterId, assigneeId, attachmentIds, List.of());
    }
}
