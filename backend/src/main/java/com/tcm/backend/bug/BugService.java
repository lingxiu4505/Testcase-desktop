package com.tcm.backend.bug;

import com.tcm.backend.project.Project;
import com.tcm.backend.project.ProjectAccess;
import com.tcm.backend.project.ProjectRepository;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.storage.Attachment;
import com.tcm.backend.storage.FileStorageService;
import com.tcm.backend.testcase.TestCase;
import com.tcm.backend.testcase.TestCaseRepository;
import com.tcm.backend.testrun.TestResult;
import com.tcm.backend.testrun.TestResultRepository;
import com.tcm.backend.user.User;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.dto.BugDto;
import com.tcm.common.dto.BugHistoryDto;
import com.tcm.common.enums.BugActor;
import com.tcm.common.enums.BugStatus;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.Severity;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TV4 - Quan ly loi (SRS 3.7).
 * <ul>
 *   <li>Vong doi trang thai: {@link BugStatus#canTransitionTo} - chuyen sai buoc -> 400 INVALID_TRANSITION.</li>
 *   <li>Ai duoc chuyen: {@link BugActor} - Developer duoc giao: IN_PROGRESS/FIXED;
 *       Tester/PM: phan cong, RETEST, CLOSED, REOPENED. Admin chi xem. Sai nguoi -> 403 BUG_FORBIDDEN.</li>
 *   <li>Moi thao tac deu qua {@link ProjectAccess}: nguoi ngoai du an -> 403.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class BugService {

    static final int MAX_TITLE_LENGTH = 255;

    private final BugRepository bugRepository;
    private final BugHistoryRepository historyRepository;
    private final BugAttachmentQueries attachmentQueries;
    private final ProjectAccess projectAccess;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TestCaseRepository testCaseRepository;
    private final TestResultRepository testResultRepository;
    private final FileStorageService storageService;

    // ------------------------------------------------------------------ Xem

    /** Danh sach loi cua du an; cac bo loc null = bo qua. */
    @Transactional(readOnly = true)
    public List<BugDto> list(Long projectId, BugStatus status, Severity severity, Long assigneeId) {
        projectAccess.check(projectId);
        List<Bug> bugs = bugRepository.search(projectId, status, severity, assigneeId);
        Map<Long, List<Long>> attachments = attachmentIds(bugs.stream().map(Bug::getId).toList());
        return bugs.stream().map(b -> toDto(b, attachments.getOrDefault(b.getId(), List.of()))).toList();
    }

    @Transactional(readOnly = true)
    public BugDto find(Long projectId, Long bugId) {
        projectAccess.check(projectId);
        return toDto(load(projectId, bugId));
    }

    /** Lich su chuyen trang thai, cu nhat truoc. */
    @Transactional(readOnly = true)
    public List<BugHistoryDto> history(Long projectId, Long bugId) {
        projectAccess.check(projectId);
        load(projectId, bugId);
        return historyRepository.findByBugIdOrderByChangedAtAscIdAsc(bugId).stream()
                .map(BugService::toDto)
                .toList();
    }

    // ------------------------------------------------------------------ Tao / sua

    /**
     * Tao Bug (thuong tu Test Case / Test Result bi Fail). Co testResultId ma khong co testCaseId
     * thi lay Test Case cua ket qua do. Bo trong buoc tai hien -> tu soan tu Test Case.
     */
    @Transactional
    public BugDto create(Long projectId, BugDto dto) {
        Project project = projectAccess.check(projectId);
        User me = CurrentUser.get();
        requireQa(me, "Chỉ Tester hoặc Project Manager mới được tạo báo cáo lỗi");
        if (dto == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Thiếu dữ liệu lỗi");
        }

        TestResult result = dto.testResultId() == null ? null : loadResult(projectId, dto.testResultId());
        TestCase testCase = null;
        if (dto.testCaseId() != null) {
            testCase = loadTestCase(projectId, dto.testCaseId());
            if (result != null && !result.getTestCase().getId().equals(testCase.getId())) {
                throw BusinessException.badRequest("TEST_RESULT_MISMATCH",
                        "Kết quả thực thi không thuộc Test Case đã chọn");
            }
        } else if (result != null) {
            testCase = result.getTestCase();
        }

        Bug bug = new Bug();
        bug.setProject(project);
        bug.setCode(nextCode(projectId));
        bug.setTitle(requireTitle(dto.title(), testCase));
        bug.setDescription(blankToNull(dto.description()));
        String steps = blankToNull(dto.stepsToReproduce());
        if (steps == null && testCase != null) {
            String actual = result != null && !BugSteps.isBlank(result.getActualResult())
                    ? result.getActualResult() : testCase.getActualResult();
            steps = BugSteps.compose(testCase.getPrecondition(), testCase.getSteps(), testCase.getTestData(),
                    testCase.getExpectedResult(), actual);
        }
        bug.setStepsToReproduce(steps);
        bug.setSeverity(dto.severity() == null ? Severity.MAJOR : dto.severity());
        bug.setPriority(dto.priority() == null ? Priority.MEDIUM : dto.priority());
        bug.setTestCase(testCase);
        bug.setTestResult(result);
        bug.setReporter(me);
        bugRepository.save(bug);
        log(bug, null, BugStatus.NEW, "Tạo lỗi");
        return toDto(bug, List.of());
    }

    /** Sua noi dung loi: nguoi bao loi hoac PM (Admin chi xem). Trang thai/nguoi xu ly doi qua API rieng. */
    @Transactional
    public BugDto update(Long projectId, Long bugId, BugDto dto) {
        projectAccess.check(projectId);
        Bug bug = load(projectId, bugId);
        User me = CurrentUser.get();
        boolean isReporter = bug.getReporter().getId().equals(me.getId());
        if (me.getRole() == Role.ADMIN || (!isReporter && me.getRole() != Role.PROJECT_MANAGER)) {
            throw forbidden("Chỉ người báo lỗi hoặc Project Manager mới được sửa lỗi");
        }
        if (dto == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Thiếu dữ liệu lỗi");
        }
        bug.setTitle(requireTitle(dto.title(), null));
        bug.setDescription(blankToNull(dto.description()));
        bug.setStepsToReproduce(blankToNull(dto.stepsToReproduce()));
        if (dto.severity() != null) {
            bug.setSeverity(dto.severity());
        }
        if (dto.priority() != null) {
            bug.setPriority(dto.priority());
        }
        return toDto(bug);
    }

    // ------------------------------------------------------------------ Phan cong / trang thai

    /** Phan cong (hoac chuyen giao) Developer xu ly loi; loi NEW tu chuyen sang ASSIGNED. */
    @Transactional
    public BugDto assign(Long projectId, Long bugId, Long developerId) {
        projectAccess.check(projectId);
        Bug bug = load(projectId, bugId);
        requireQa(CurrentUser.get(), "Chỉ Tester hoặc Project Manager mới được phân công xử lý lỗi");
        if (bug.getStatus() == BugStatus.CLOSED) {
            throw BusinessException.badRequest("BUG_CLOSED", "Lỗi đã đóng, không thể phân công lại");
        }
        if (developerId == null) {
            throw BusinessException.badRequest("ASSIGNEE_REQUIRED", "Chưa chọn Developer xử lý lỗi");
        }
        User dev = userRepository.findById(developerId)
                .orElseThrow(() -> BusinessException.notFound("User", developerId));
        if (dev.getRole() != Role.DEVELOPER) {
            throw BusinessException.badRequest("ASSIGNEE_NOT_DEVELOPER", "Chỉ phân công lỗi cho Developer");
        }
        if (!dev.isActive()) {
            throw BusinessException.badRequest("USER_DISABLED", "Tài khoản '" + dev.getUsername() + "' đang bị khóa");
        }
        if (!projectRepository.isOwnerOrMember(projectId, developerId)) {
            throw BusinessException.badRequest("ASSIGNEE_NOT_MEMBER", "Developer phải là thành viên dự án");
        }
        boolean reassign = bug.getAssignee() != null;
        bug.setAssignee(dev);
        if (bug.getStatus() == BugStatus.NEW) {
            changeStatus(bug, BugStatus.ASSIGNED, "Phân công cho " + dev.getFullName());
        } else {
            // giu nguyen trang thai, van ghi lai lich su chuyen giao
            log(bug, bug.getStatus(), bug.getStatus(),
                    (reassign ? "Chuyển giao cho " : "Phân công cho ") + dev.getFullName());
        }
        return toDto(bug);
    }

    /** Chuyen trang thai theo vong doi; kiem tra buoc hop le (400) roi den quyen (403). */
    @Transactional
    public BugDto transition(Long projectId, Long bugId, BugStatus target, String comment) {
        projectAccess.check(projectId);
        Bug bug = load(projectId, bugId);
        if (target == null) {
            throw BusinessException.badRequest("STATUS_REQUIRED", "Chưa chọn trạng thái mới");
        }
        BugStatus current = bug.getStatus();
        if (!current.canTransitionTo(target)) {
            throw invalidTransition(current, target);
        }
        if (target == BugStatus.ASSIGNED && bug.getAssignee() == null) {
            throw BusinessException.badRequest("ASSIGNEE_REQUIRED",
                    "Hãy phân công Developer (chức năng Phân công) trước khi chuyển sang trạng thái Đã phân công");
        }
        User me = CurrentUser.get();
        boolean isAssignee = bug.getAssignee() != null && bug.getAssignee().getId().equals(me.getId());
        // Admin quan tri he thong, chi xem Bug (BugActor dung chung van cho moi vai tro tru Developer)
        if (me.getRole() == Role.ADMIN || !BugActor.canMoveTo(target, me.getRole(), isAssignee)) {
            throw forbidden(BugActor.forTarget(target) == BugActor.ASSIGNEE
                    ? "Chỉ Developer được giao lỗi này mới được chuyển sang " + target
                    : "Chỉ Tester hoặc Project Manager mới được chuyển lỗi sang " + target);
        }
        changeStatus(bug, target, blankToNull(comment));
        return toDto(bug);
    }

    // ------------------------------------------------------------------ Anh minh chung

    /** Dinh kem anh minh chung cho loi (moi thanh vien du an, tru Admin - Admin chi xem). */
    @Transactional
    public BugDto attach(Long projectId, Long bugId, MultipartFile file) {
        projectAccess.check(projectId);
        if (CurrentUser.get().getRole() == Role.ADMIN) {
            throw forbidden("Admin chỉ được xem lỗi, không đính kèm minh chứng");
        }
        Bug bug = load(projectId, bugId);
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("FILE_REQUIRED", "Chưa chọn tệp ảnh");
        }
        storageService.store(Attachment.OwnerType.BUG, bug.getId(), file);
        return toDto(bug);
    }

    // ------------------------------------------------------------------ Noi bo

    private void changeStatus(Bug bug, BugStatus target, String comment) {
        BugStatus current = bug.getStatus();
        if (!current.canTransitionTo(target)) {
            throw invalidTransition(current, target);
        }
        bug.setStatus(target);
        log(bug, current, target, comment);
    }

    private void log(Bug bug, BugStatus from, BugStatus to, String comment) {
        BugHistory h = new BugHistory();
        h.setBug(bug);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(CurrentUser.get());
        h.setComment(comment);
        historyRepository.save(h);
    }

    private Bug load(Long projectId, Long bugId) {
        return bugRepository.findByIdAndProjectId(bugId, projectId)
                .orElseThrow(() -> BusinessException.notFound("Bug", bugId));
    }

    private TestCase loadTestCase(Long projectId, Long testCaseId) {
        return testCaseRepository.findById(testCaseId)
                .filter(tc -> tc.getProject().getId().equals(projectId))
                .orElseThrow(() -> BusinessException.notFound("TestCase", testCaseId));
    }

    private TestResult loadResult(Long projectId, Long resultId) {
        return testResultRepository.findById(resultId)
                .filter(r -> r.getTestCase().getProject().getId().equals(projectId))
                .orElseThrow(() -> BusinessException.notFound("TestResult", resultId));
    }

    /** BUG-0001, BUG-0002... bo qua ma da ton tai. */
    private String nextCode(Long projectId) {
        long n = bugRepository.countByProjectId(projectId) + 1;
        String code;
        do {
            code = "BUG-%04d".formatted(n++);
        } while (bugRepository.existsByProjectIdAndCode(projectId, code));
        return code;
    }

    /** Tieu de bat buoc; tao tu Test Case ma bo trong tieu de -> tu dat theo Test Case. */
    private static String requireTitle(String title, TestCase testCase) {
        String t = blankToNull(title);
        if (t == null && testCase != null) {
            t = "Test Case " + testCase.getCode() + " thất bại: " + testCase.getName();
        }
        if (t == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Tiêu đề lỗi không được để trống");
        }
        t = t.strip();
        return t.length() <= MAX_TITLE_LENGTH ? t : t.substring(0, MAX_TITLE_LENGTH);
    }

    /** Ben kiem thu cua du an: Tester, PM. Admin chi xem, Developer khong. */
    private static void requireQa(User me, String message) {
        if (me.getRole() == Role.ADMIN || !BugActor.QA.allows(me.getRole(), false)) {
            throw forbidden(message);
        }
    }

    private Map<Long, List<Long>> attachmentIds(List<Long> bugIds) {
        if (bugIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Long>> result = new HashMap<>();
        for (Object[] row : attachmentQueries.findOwnerAndIds(Attachment.OwnerType.BUG, bugIds)) {
            result.computeIfAbsent((Long) row[0], k -> new ArrayList<>()).add((Long) row[1]);
        }
        return result;
    }

    private BugDto toDto(Bug b) {
        return toDto(b, attachmentIds(List.of(b.getId())).getOrDefault(b.getId(), List.of()));
    }

    private static BugDto toDto(Bug b, List<Long> attachmentIds) {
        return new BugDto(b.getId(), b.getProject().getId(), b.getCode(), b.getTitle(), b.getDescription(),
                b.getStepsToReproduce(), b.getSeverity(), b.getPriority(), b.getStatus(),
                b.getTestCase() == null ? null : b.getTestCase().getId(),
                b.getTestResult() == null ? null : b.getTestResult().getId(),
                b.getReporter().getId(),
                b.getAssignee() == null ? null : b.getAssignee().getId(),
                attachmentIds);
    }

    private static BugHistoryDto toDto(BugHistory h) {
        return new BugHistoryDto(h.getId(), h.getBug().getId(), h.getFromStatus(), h.getToStatus(),
                h.getChangedBy().getId(), h.getChangedBy().getFullName(), h.getComment(), h.getChangedAt());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static BusinessException invalidTransition(BugStatus from, BugStatus to) {
        return BusinessException.badRequest("INVALID_TRANSITION",
                "Không thể chuyển lỗi từ " + from + " sang " + to
                        + (from.nextStatuses().isEmpty() ? " (lỗi đã đóng)" : " - bước hợp lệ: " + from.nextStatuses()));
    }

    private static BusinessException forbidden(String message) {
        return new BusinessException(HttpStatus.FORBIDDEN, "BUG_FORBIDDEN", message);
    }
}
