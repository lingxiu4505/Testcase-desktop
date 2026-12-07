package com.tcm.common.dto;

import com.tcm.common.enums.BugStatus;

import java.time.Instant;

/** Mot lan doi trang thai Bug (SRS 3.7). fromStatus = null: lan tao loi. */
public record BugHistoryDto(
        Long id,
        Long bugId,
        BugStatus fromStatus,
        BugStatus toStatus,
        Long changedById,
        String changedByName,
        String comment,
        Instant changedAt
) {
}
