package com.tcm.backend.report;

import com.tcm.backend.bug.BugRepository;
import com.tcm.backend.requirement.RequirementRepository;
import com.tcm.backend.testcase.TestCaseRepository;
import com.tcm.common.dto.DashboardDto;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** TV4 - Thong ke va bao cao (SRS 3.8). */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final TestCaseRepository testCaseRepository;
    private final RequirementRepository requirementRepository;
    private final BugRepository bugRepository;

    @Transactional(readOnly = true)
    public DashboardDto dashboard(Long projectId) {
        long total = testCaseRepository.countByProjectId(projectId);

        Map<TestStatus, Long> statusCounts = new EnumMap<>(TestStatus.class);
        for (TestStatus s : TestStatus.values()) {
            statusCounts.put(s, testCaseRepository.countByProjectIdAndStatus(projectId, s));
        }
        long executed = total - statusCounts.get(TestStatus.NOT_RUN);

        Map<Severity, Long> bugsBySeverity = new EnumMap<>(Severity.class);
        for (Severity s : Severity.values()) {
            bugsBySeverity.put(s, bugRepository.countByProjectIdAndSeverity(projectId, s));
        }

        long reqTotal = requirementRepository.countByProjectId(projectId);
        long reqCovered = testCaseRepository.countCoveredRequirements(projectId);

        return new DashboardDto(
                total,
                percent(executed, total),
                bugRepository.countByProjectId(projectId),
                percent(reqCovered, reqTotal),
                statusCounts,
                bugsBySeverity,
                List.of() // TODO(TV4): tien do tung thanh vien (group by assignee)
        );
    }

    private static double percent(long part, long whole) {
        return whole == 0 ? 0 : Math.round(part * 1000.0 / whole) / 10.0;
    }

    // TODO(TV4): xuat bao cao kiem thu (Excel qua Apache POI, hoac PDF qua PDFBox)
}
