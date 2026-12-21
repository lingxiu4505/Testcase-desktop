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
        List<Long> attachmentIds,
        List<AttachmentDto> attachments
) {

    /** Giu tuong thich voi code cu (chua co danh sach minh chung day du). */
    public TestResultDto(Long id, Long testRunId, Long testCaseId, Long testerId, TestStatus status,
                         String actualResult, String note, Instant executedAt, List<Long> attachmentIds) {
        this(id, testRunId, testCaseId, testerId, status, actualResult, note, executedAt, attachmentIds, List.of());
    }
}
