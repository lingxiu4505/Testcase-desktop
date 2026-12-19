package com.tcm.backend.testrun;

import com.tcm.backend.project.Project;
import com.tcm.backend.project.ProjectAccess;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.storage.Attachment;
import com.tcm.backend.storage.AttachmentRepository;
import com.tcm.backend.storage.FileStorageService;
import com.tcm.backend.testcase.TestCase;
import com.tcm.backend.testcase.TestCaseService;
import com.tcm.common.dto.TestResultDto;
import com.tcm.common.dto.TestRunDto;
import com.tcm.common.enums.TestRunStatus;
import com.tcm.common.enums.TestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * TV3 - Quan ly thuc thi kiem thu (SRS 3.6).
 * <p>Moi dong test_results = 1 lan thuc thi. Lan dau nhap ket qua ghi vao dong NOT_RUN duoc tao san
 * khi lap dot; thuc thi lai (re-test) trong cung dot tao dong moi -> giu nguyen lich su va Bug
 * tro toi ket qua cu khong bi doi. Danh sach ket qua cua dot chi lay lan moi nhat cua moi Test Case.
 */
@Service
@RequiredArgsConstructor
public class TestRunService {

    static final int MAX_NAME_LENGTH = 200;

    private final TestRunRepository runRepository;
    private final TestResultRepository resultRepository;
    private final AttachmentRepository attachmentRepository;
    private final ProjectAccess projectAccess;
    private final TestCaseService testCaseService;
    private final FileStorageService fileStorageService;

    // ------------------------------------------------------------------ Dot kiem thu

    @Transactional(readOnly = true)
    public List<TestRunDto> list(Long projectId) {
        projectAccess.check(projectId);
        Map<Long, Set<Long>> casesByRun = new HashMap<>();
        for (TestResult r : resultRepository.findByTestRunProjectId(projectId)) {
            casesByRun.computeIfAbsent(r.getTestRun().getId(), k -> new LinkedHashSet<>()).add(r.getTestCase().getId());
        }
        return runRepository.findByProjectIdOrderByIdDesc(projectId).stream()
                .map(run -> toDto(run, casesByRun.getOrDefault(run.getId(), Set.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public TestRunDto find(Long projectId, Long runId) {
        projectAccess.check(projectId);
        TestRun run = getRun(projectId, runId);
        return toDto(run, caseIds(resultRepository.findByTestRunIdOrderByIdAsc(runId)));
    }

    /** Tao dot kiem thu tu cac Test Case da chon; moi Test Case co san 1 ket qua NOT_RUN. */
    @Transactional
    public TestRunDto create(Long projectId, TestRunDto dto) {
        Project project = testCaseService.checkEdit(projectId);
        if (dto == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Thiếu dữ liệu đợt kiểm thử");
        }
        String name = dto.name() == null ? "" : dto.name().strip();
        if (name.isEmpty()) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Tên đợt kiểm thử không được để trống");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Tên đợt kiểm thử tối đa " + MAX_NAME_LENGTH + " ký tự");
        }
        if (dto.startDate() != null && dto.endDate() != null && dto.endDate().isBefore(dto.startDate())) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Ngày kết thúc phải sau ngày bắt đầu");
        }
        if (dto.testCaseIds() == null || dto.testCaseIds().isEmpty()) {
            throw BusinessException.badRequest("NO_TEST_CASE", "Chọn ít nhất một Test Case cho đợt kiểm thử");
        }
        Set<Long> caseIds = new LinkedHashSet<>(dto.testCaseIds());
        List<TestCase> cases = caseIds.stream().map(id -> testCaseService.get(projectId, id)).toList();

        TestRun run = new TestRun();
        run.setProject(project);
        run.setName(name);
        run.setDescription(dto.description() == null || dto.description().isBlank() ? null : dto.description().strip());
        run.setStartDate(dto.startDate());
        run.setEndDate(dto.endDate());
        run.setCreatedBy(CurrentUser.get());
        runRepository.save(run);

        for (TestCase tc : cases) {
            TestResult r = new TestResult();
            r.setTestRun(run);
            r.setTestCase(tc);
            resultRepository.save(r);
        }
        return toDto(run, caseIds);
    }

    /** Doi trang thai dot: chi PLANNED -> IN_PROGRESS -> COMPLETED; tu dien ngay bat dau/ket thuc neu trong. */
    @Transactional
    public TestRunDto changeStatus(Long projectId, Long runId, TestRunStatus target) {
        testCaseService.checkEdit(projectId);
        TestRun run = getRun(projectId, runId);
        if (!run.getStatus().canTransitionTo(target)) {
            throw BusinessException.badRequest("INVALID_TRANSITION",
                    "Không thể chuyển đợt kiểm thử từ " + run.getStatus() + " sang " + target);
        }
        applyStatus(run, target);
        return toDto(run, caseIds(resultRepository.findByTestRunIdOrderByIdAsc(runId)));
    }

    /** Xoa dot kiem thu (chi PM; Admin chi xem); ket qua cua dot bi xoa theo (ON DELETE CASCADE). */
    @Transactional
    public void delete(Long projectId, Long runId) {
        projectAccess.checkProjectManager(projectId);   // chi PM; Admin chi xem
        runRepository.delete(getRun(projectId, runId));
        fileStorageService.purgeOrphans();   // anh minh chung cua cac ket qua bi xoa theo
    }

    // ------------------------------------------------------------------ Ket qua

    /** Ket qua hien tai cua dot: moi Test Case lay lan thuc thi moi nhat. */
    @Transactional(readOnly = true)
    public List<TestResultDto> results(Long projectId, Long runId) {
        projectAccess.check(projectId);
        getRun(projectId, runId);
        Map<Long, TestResult> latest = new LinkedHashMap<>();
        for (TestResult r : resultRepository.findByTestRunIdOrderByIdAsc(runId)) {
            latest.put(r.getTestCase().getId(), r);   // id tang dan -> dong sau la lan moi hon
        }
        return toDtos(latest.values());
    }

    /**
     * Tester nhap ket qua thuc te + trang thai (SRS 3.6); dong bo trang thai moi nhat len Test Case.
     * Dot PLANNED tu chuyen sang IN_PROGRESS; dot COMPLETED khong nhan ket qua moi.
     * Ket qua da nhap truoc do -> tao lan thuc thi moi (giu lich su), tra ve dong moi.
     */
    @Transactional
    public TestResultDto record(Long projectId, Long resultId, TestStatus status, String actualResult, String note) {
        testCaseService.checkEdit(projectId);
        TestResult current = resultRepository.findById(resultId)
                .filter(r -> r.getTestRun().getProject().getId().equals(projectId))
                .orElseThrow(() -> BusinessException.notFound("TestResult", resultId));
        if (status == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Chọn trạng thái thực thi (Pass/Fail/Blocked/Not Run)");
        }
        String actual = blankToNull(actualResult);
        if (status == TestStatus.FAIL && actual == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Nhập kết quả thực tế khi Test Case bị Fail");
        }
        TestRun run = current.getTestRun();
        if (run.getStatus() == TestRunStatus.COMPLETED) {
            throw BusinessException.badRequest("RUN_COMPLETED", "Đợt kiểm thử đã hoàn thành - không nhập kết quả được nữa");
        }
        if (run.getStatus() == TestRunStatus.PLANNED) {
            applyStatus(run, TestRunStatus.IN_PROGRESS);
        }

        TestResult target = current;
        if (current.getExecutedAt() != null) {
            target = new TestResult();
            target.setTestRun(run);
            target.setTestCase(current.getTestCase());
        }
        target.setStatus(status);
        target.setActualResult(actual);
        target.setNote(blankToNull(note));
        target.setTester(CurrentUser.get());
        target.setExecutedAt(Instant.now());
        resultRepository.save(target);

        TestCase tc = target.getTestCase();
        tc.setStatus(status);
        tc.setActualResult(actual);
        return toDtos(List.of(target)).get(0);
    }

    /** Lich su thuc thi cua 1 Test Case qua moi dot (moi nhat truoc). */
    @Transactional(readOnly = true)
    public List<TestResultDto> history(Long projectId, Long testCaseId) {
        projectAccess.check(projectId);
        testCaseService.get(projectId, testCaseId);
        return toDtos(resultRepository.findByTestCaseIdAndExecutedAtIsNotNullOrderByExecutedAtDescIdDesc(testCaseId));
    }

    // ------------------------------------------------------------------ Noi bo

    private TestRun getRun(Long projectId, Long runId) {
        return runRepository.findByIdAndProjectId(runId, projectId)
                .orElseThrow(() -> BusinessException.notFound("TestRun", runId));
    }

    private static void applyStatus(TestRun run, TestRunStatus target) {
        run.setStatus(target);
        LocalDate today = LocalDate.now();
        if (target == TestRunStatus.IN_PROGRESS && run.getStartDate() == null) {
            run.setStartDate(today);
        }
        if (target == TestRunStatus.COMPLETED && run.getEndDate() == null) {
            run.setEndDate(run.getStartDate() != null && run.getStartDate().isAfter(today) ? run.getStartDate() : today);
        }
    }

    private static Set<Long> caseIds(List<TestResult> results) {
        Set<Long> ids = new LinkedHashSet<>();
        results.forEach(r -> ids.add(r.getTestCase().getId()));
        return ids;
    }

    private List<TestResultDto> toDtos(Collection<TestResult> results) {
        if (results.isEmpty()) {
            return List.of();
        }
        List<Long> ids = results.stream().map(TestResult::getId).toList();
        Map<Long, List<Long>> attachments = new HashMap<>();
        for (Attachment a : attachmentRepository.findByOwnerTypeAndOwnerIdInOrderByIdAsc(Attachment.OwnerType.TEST_RESULT, ids)) {
            attachments.computeIfAbsent(a.getOwnerId(), k -> new ArrayList<>()).add(a.getId());
        }
        return results.stream().map(r -> toDto(r, attachments.getOrDefault(r.getId(), List.of()))).toList();
    }

    private static TestRunDto toDto(TestRun run, Collection<Long> caseIds) {
        return new TestRunDto(run.getId(), run.getProject().getId(), run.getName(), run.getDescription(),
                run.getStatus(), run.getStartDate(), run.getEndDate(), List.copyOf(caseIds));
    }

    private static TestResultDto toDto(TestResult r, List<Long> attachmentIds) {
        return new TestResultDto(r.getId(), r.getTestRun().getId(), r.getTestCase().getId(),
                r.getTester() == null ? null : r.getTester().getId(),
                r.getStatus(), r.getActualResult(), r.getNote(), r.getExecutedAt(), List.copyOf(attachmentIds));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
