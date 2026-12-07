package com.tcm.common.dto;

import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;

import java.util.List;
import java.util.Map;

/** So lieu Dashboard (SRS 3.8). */
public record DashboardDto(
        long totalTestCases,
        double executionProgress,       // % da thuc thi
        long totalBugs,
        double requirementCoverage,     // % yeu cau co it nhat 1 Test Case
        Map<TestStatus, Long> statusCounts,
        Map<Severity, Long> bugsBySeverity,
        List<MemberProgress> memberProgress
) {
    public record MemberProgress(Long userId, String fullName, long assigned, long executed) {
    }
}
