package com.tcm.backend.report;

import com.tcm.common.dto.DashboardDto;

import java.time.Instant;
import java.util.List;

/** Du lieu da gom san de ghi ra file bao cao (khong phu thuoc JPA). */
record ReportData(
        String projectCode,
        String projectName,
        String exportedBy,
        Instant exportedAt,
        DashboardDto dashboard,
        double passRate,
        List<TestCaseRow> testCases,
        List<BugRow> bugs
) {

    record TestCaseRow(String code, String name, String requirementCode, String priority, String status,
                       String assignee, String actualResult) {
    }

    record BugRow(String code, String title, String severity, String priority, String status,
                  String testCaseCode, String reporter, String assignee, Instant createdAt) {
    }
}
