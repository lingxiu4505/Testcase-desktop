package com.tcm.backend.report;

import com.tcm.backend.bug.Bug;
import com.tcm.backend.bug.BugRepository;
import com.tcm.backend.project.Project;
import com.tcm.backend.project.ProjectAccess;
import com.tcm.backend.requirement.RequirementRepository;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.testcase.TestCase;
import com.tcm.backend.testcase.TestCaseRepository;
import com.tcm.backend.user.User;
import com.tcm.common.dto.DashboardDto;
import com.tcm.common.dto.DashboardDto.MemberProgress;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.Severity;
import com.tcm.common.enums.TestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** TV4 - Thong ke va bao cao (SRS 3.8). Moi thanh vien du an deu xem/xuat duoc. */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final TestCaseRepository testCaseRepository;
    private final RequirementRepository requirementRepository;
    private final BugRepository bugRepository;
    private final ReportQueries reportQueries;
    private final ProjectAccess projectAccess;

    @Transactional(readOnly = true)
    public DashboardDto dashboard(Long projectId) {
        Project project = projectAccess.check(projectId);
        return compute(project);
    }

    /** Xuat bao cao kiem thu ra Excel: Tong quan, danh sach Test Case + ket qua, danh sach Bug. */
    @Transactional(readOnly = true)
    public byte[] exportExcel(Long projectId) {
        Project project = projectAccess.check(projectId);
        DashboardDto d = compute(project);

        List<ReportData.TestCaseRow> testCases = testCaseRepository.findByProjectId(projectId).stream()
                .sorted(Comparator.comparing(TestCase::getCode, Comparator.nullsLast(String::compareTo)))
                .map(tc -> new ReportData.TestCaseRow(tc.getCode(), tc.getName(),
                        tc.getRequirement() == null ? null : tc.getRequirement().getCode(),
                        name(tc.getPriority()), name(tc.getStatus()),
                        fullName(tc.getAssignee()), tc.getActualResult()))
                .toList();
        List<ReportData.BugRow> bugs = bugRepository.findByProjectId(projectId).stream()
                .sorted(Comparator.comparing(Bug::getCode))
                .map(b -> new ReportData.BugRow(b.getCode(), b.getTitle(), name(b.getSeverity()),
                        name(b.getPriority()), name(b.getStatus()),
                        b.getTestCase() == null ? null : b.getTestCase().getCode(),
                        fullName(b.getReporter()), fullName(b.getAssignee()), b.getCreatedAt()))
                .toList();

        ReportData data = new ReportData(project.getCode(), project.getName(), CurrentUser.get().getFullName(),
                Instant.now(), d, passRate(d.statusCounts()), testCases, bugs);
        return ReportExcelWriter.write(data);
    }

    // ------------------------------------------------------------------ Tinh toan

    private DashboardDto compute(Project project) {
        Long projectId = project.getId();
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
                memberProgress(project)
        );
    }

    /**
     * Tien do tung thanh vien: so Test Case duoc giao / da thuc thi. Gom ca Tester cua du an
     * chua duoc giao Test Case nao (0/0) de PM thay ai dang ranh. Sap xep theo ten.
     */
    private List<MemberProgress> memberProgress(Project project) {
        Map<Long, MemberProgress> byUser = new LinkedHashMap<>();
        for (Object[] row : reportQueries.progressByAssignee(project.getId(), TestStatus.NOT_RUN)) {
            Long userId = (Long) row[0];
            byUser.put(userId, new MemberProgress(userId, (String) row[1], toLong(row[2]), toLong(row[3])));
        }
        Set<User> people = new LinkedHashSet<>(project.getMembers());
        people.add(project.getOwner());
        for (User u : people) {
            if (u.getRole() == Role.TESTER && !byUser.containsKey(u.getId())) {
                byUser.put(u.getId(), new MemberProgress(u.getId(), u.getFullName(), 0, 0));
            }
        }
        List<MemberProgress> result = new ArrayList<>(byUser.values());
        result.sort(Comparator.comparing(MemberProgress::fullName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    /** Ty le Pass tren so Test Case da thuc thi (Pass + Fail + Blocked). */
    static double passRate(Map<TestStatus, Long> statusCounts) {
        long pass = statusCounts.getOrDefault(TestStatus.PASS, 0L);
        long executed = pass + statusCounts.getOrDefault(TestStatus.FAIL, 0L)
                + statusCounts.getOrDefault(TestStatus.BLOCKED, 0L);
        return percent(pass, executed);
    }

    /** Phan tram lam tron 1 chu so thap phan; whole = 0 -> 0. */
    static double percent(long part, long whole) {
        return whole == 0 ? 0 : Math.round(part * 1000.0 / whole) / 10.0;
    }

    private static long toLong(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }

    private static String name(Enum<?> e) {
        return e == null ? null : e.name();
    }

    private static String fullName(User u) {
        return u == null ? null : u.getFullName();
    }
}
