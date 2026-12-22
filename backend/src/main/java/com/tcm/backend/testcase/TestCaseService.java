package com.tcm.backend.testcase;

import com.tcm.backend.project.ProductModule;
import com.tcm.backend.project.ProductModuleRepository;
import com.tcm.backend.project.Project;
import com.tcm.backend.project.ProjectAccess;
import com.tcm.backend.project.ProjectRepository;
import com.tcm.backend.requirement.RequirementService;
import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.storage.FileStorageService;
import com.tcm.backend.testcase.excel.TestCaseExcelService;
import com.tcm.backend.testcase.excel.TestCaseExcelService.ImportRow;
import com.tcm.backend.testcase.excel.TestCaseExcelService.ParseResult;
import com.tcm.backend.user.User;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.dto.RequirementDto;
import com.tcm.common.dto.TestCaseAssignRequest;
import com.tcm.common.dto.TestCaseDto;
import com.tcm.common.enums.Priority;
import com.tcm.common.enums.ReviewStatus;
import com.tcm.common.enums.Role;
import com.tcm.common.enums.TestCaseOrigin;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TV3 - Quan ly Test Case (SRS 3.5): them/sua/xoa, tim kiem/loc, phan loai theo module,
 * phan cong cho Tester, import/export Excel.
 * Quyen: thanh vien du an xem duoc; them/sua/xoa chi PM, Tester (Admin, Developer chi xem); phan cong chi PM.
 */
@Service
@RequiredArgsConstructor
public class TestCaseService {

    static final int MAX_CODE_LENGTH = TestCaseExcelService.MAX_CODE_LENGTH;
    static final int MAX_NAME_LENGTH = TestCaseExcelService.MAX_NAME_LENGTH;
    private static final Pattern ROW_NUMBER = Pattern.compile("^Dòng (\\d+):");

    private final TestCaseRepository testCaseRepository;
    private final ProjectAccess projectAccess;
    private final ProjectRepository projectRepository;
    private final ProductModuleRepository moduleRepository;
    private final RequirementService requirementService;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final TestCaseCodeGenerator codeGenerator;
    private final TestCaseExcelService excelService;

    // ------------------------------------------------------------------ Xem / tim kiem

    @Transactional(readOnly = true)
    public List<TestCaseDto> list(Long projectId, TestCaseFilter filter) {
        projectAccess.check(projectId);
        TestCaseFilter f = filter == null ? TestCaseFilter.none() : filter;
        Set<Long> moduleIds = f.moduleId() == null ? null : moduleWithDescendants(projectId, f.moduleId());
        return testCaseRepository.findAll(TestCaseSpecs.of(projectId, f, moduleIds), Sort.by("code", "id")).stream()
                .map(TestCaseMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public TestCaseDto find(Long projectId, Long id) {
        projectAccess.check(projectId);
        return TestCaseMapper.toDto(get(projectId, id));
    }

    // ------------------------------------------------------------------ Them / sua / xoa

    @Transactional
    public TestCaseDto create(Long projectId, TestCaseDto dto) {
        Project project = checkEdit(projectId);
        TestCase tc = newEntity(project, dto, TestCaseOrigin.MANUAL);
        return TestCaseMapper.toDto(testCaseRepository.save(tc));
    }

    @Transactional
    public TestCaseDto update(Long projectId, Long id, TestCaseDto dto) {
        checkEdit(projectId);
        TestCase tc = get(projectId, id);
        requireDto(dto);
        String code = normalize(dto.code());
        if (code != null && !code.equals(tc.getCode())) {
            ensureCodeAvailable(projectId, code);
            tc.setCode(code);
        }
        apply(tc, projectId, dto);
        return TestCaseMapper.toDto(tc);
    }

    /** Xoa Test Case; ket qua thuc thi lien quan bi xoa theo (ON DELETE CASCADE), Bug giu lai (SET NULL). */
    @Transactional
    public void delete(Long projectId, Long id) {
        checkEdit(projectId);
        testCaseRepository.delete(get(projectId, id));
        fileStorageService.purgeOrphans();   // anh minh chung cua cac ket qua thuc thi bi xoa theo
    }

    /**
     * Luu ban nhap AI da duyet (NFR08). Nguoi sinh / duyet (PM hoac Tester) tu dong phu trach cac
     * Test Case nay, giong nhu tu bam "Nhan viec"; PM van phan cong lai duoc.
     */
    @Transactional
    public List<TestCaseDto> saveApprovedAiDrafts(Long projectId, List<TestCaseDto> drafts) {
        Project project = checkEdit(projectId);
        User me = loadAssignee(projectId, CurrentUser.get().getId());   // thanh vien, dang hoat dong, khong phai Developer
        return drafts.stream().map(d -> {
            TestCase tc = newEntity(project, d, TestCaseOrigin.AI_GENERATED);
            tc.setReviewStatus(ReviewStatus.APPROVED);
            tc.setAssignee(me);
            return TestCaseMapper.toDto(testCaseRepository.save(tc));
        }).toList();
    }

    // ------------------------------------------------------------------ Phan cong

    /** PM phan cong nhieu Test Case cho 1 thanh vien du an; assigneeId null = bo phan cong. */
    @Transactional
    public List<TestCaseDto> assign(Long projectId, TestCaseAssignRequest request) {
        projectAccess.checkProjectManager(projectId);
        List<TestCase> cases = loadCases(projectId, request == null ? null : request.testCaseIds(),
                "Chọn ít nhất một Test Case để phân công");
        User assignee = request.assigneeId() == null ? null : loadAssignee(projectId, request.assigneeId());
        cases.forEach(c -> c.setAssignee(assignee));
        return sortedDtos(cases);
    }

    /**
     * Tester tu nhan Test Case ve minh. Chi nhan duoc Test Case chua ai phu trach (hoac da la cua minh);
     * Test Case dang giao cho nguoi khac thi bao loi - chi PM moi doi nguoi phu trach duoc.
     * Chi PM, Tester (checkEdit); Admin va Developer chi xem.
     * Tat ca hoac khong: mot Test Case khong nhan duoc thi khong nhan Test Case nao.
     */
    @Transactional
    public List<TestCaseDto> claim(Long projectId, List<Long> testCaseIds) {
        checkEdit(projectId);
        User me = CurrentUser.get();
        List<TestCase> cases = loadCases(projectId, testCaseIds, "Chọn ít nhất một Test Case để nhận");
        User assignee = loadAssignee(projectId, me.getId());   // thanh vien, dang hoat dong, khong phai Developer
        for (TestCase c : cases) {
            if (c.getAssignee() != null && !c.getAssignee().getId().equals(me.getId())) {
                throw new BusinessException(HttpStatus.CONFLICT, "TEST_CASE_TAKEN", "Test Case " + c.getCode()
                        + " đang do " + c.getAssignee().getFullName() + " phụ trách - nhờ PM phân công lại nếu cần");
            }
        }
        cases.forEach(c -> c.setAssignee(assignee));
        return sortedDtos(cases);
    }

    /** Tester tra lai Test Case minh dang phu trach (bo phan cong). Chi tra duoc Test Case cua chinh minh. */
    @Transactional
    public List<TestCaseDto> release(Long projectId, List<Long> testCaseIds) {
        checkEdit(projectId);
        User me = CurrentUser.get();
        List<TestCase> cases = loadCases(projectId, testCaseIds, "Chọn ít nhất một Test Case để trả lại");
        for (TestCase c : cases) {
            if (c.getAssignee() == null || !c.getAssignee().getId().equals(me.getId())) {
                throw new BusinessException(HttpStatus.CONFLICT, "NOT_YOUR_TEST_CASE",
                        "Test Case " + c.getCode() + " không phải Test Case bạn đang phụ trách");
            }
        }
        cases.forEach(c -> c.setAssignee(null));
        return sortedDtos(cases);
    }

    private List<TestCase> loadCases(Long projectId, List<Long> testCaseIds, String emptyMessage) {
        if (testCaseIds == null || testCaseIds.isEmpty()) {
            throw BusinessException.badRequest("NO_TEST_CASE", emptyMessage);
        }
        Set<Long> ids = new LinkedHashSet<>(testCaseIds);
        List<TestCase> cases = testCaseRepository.findByProjectIdAndIdIn(projectId, ids);
        if (cases.size() != ids.size()) {
            Set<Long> found = new HashSet<>();
            cases.forEach(c -> found.add(c.getId()));
            ids.removeAll(found);
            throw BusinessException.notFound("TestCase", ids);
        }
        return cases;
    }

    private static List<TestCaseDto> sortedDtos(List<TestCase> cases) {
        return cases.stream().sorted(Comparator.comparing(TestCase::getCode)).map(TestCaseMapper::toDto).toList();
    }

    // ------------------------------------------------------------------ Excel

    @Transactional(readOnly = true)
    public byte[] exportExcel(Long projectId, TestCaseFilter filter) {
        return excelService.export(list(projectId, filter));
    }

    /**
     * Import tat ca hoac khong dong nao: neu file co dong loi (thieu truong bat buoc, Requirement ID
     * khong ton tai, trung ma...) thi nem {@link TestCaseImportException} liet ke tung dong loi.
     */
    @Transactional
    public List<TestCaseDto> importExcel(Long projectId, InputStream in) {
        Project project = checkEdit(projectId);
        ParseResult parsed = excelService.parse(in);
        List<String> errors = new ArrayList<>(parsed.errors());

        Map<String, Long> requirementIds = new HashMap<>();
        for (RequirementDto r : requirementService.list(projectId, null)) {
            requirementIds.put(r.code().toUpperCase(Locale.ROOT), r.id());
        }
        List<TestCaseDto> dtos = new ArrayList<>();
        for (ImportRow row : parsed.rows()) {
            List<String> problems = new ArrayList<>();
            Long requirementId = null;
            if (row.requirementCode() != null) {
                requirementId = requirementIds.get(row.requirementCode().toUpperCase(Locale.ROOT));
                if (requirementId == null) {
                    problems.add("Requirement ID '" + row.requirementCode() + "' không tồn tại trong dự án");
                }
            }
            if (row.code() != null && testCaseRepository.existsByProjectIdAndCode(projectId, row.code())) {
                problems.add("Test Case ID '" + row.code() + "' đã tồn tại trong dự án (để trống để hệ thống tự sinh mã)");
            }
            if (!problems.isEmpty()) {
                errors.add("Dòng " + row.rowNumber() + ": " + String.join("; ", problems));
                continue;
            }
            dtos.add(new TestCaseDto(null, row.code(), row.name(), requirementId, null, null,
                    row.precondition(), row.steps(), row.testData(), row.expectedResult(), null,
                    row.priority(), null, null, null, TestCaseOrigin.IMPORTED, ReviewStatus.APPROVED, null));
        }
        if (!errors.isEmpty()) {
            errors.sort(Comparator.comparingInt(TestCaseService::rowNumberOf));
            throw new TestCaseImportException(errors);
        }
        return dtos.stream()
                .map(d -> TestCaseMapper.toDto(testCaseRepository.save(newEntity(project, d, TestCaseOrigin.IMPORTED))))
                .toList();
    }

    // ------------------------------------------------------------------ Dung chung cho mang khac

    /** Lay Test Case va dam bao no thuoc dung du an tren URL (khong kiem tra quyen). */
    public TestCase get(Long projectId, Long id) {
        return testCaseRepository.findByIdAndProjectId(id, projectId)
                .orElseThrow(() -> BusinessException.notFound("TestCase", id));
    }

    /**
     * Quyen thay doi du lieu kiem thu - Test Case (them/sua/xoa/import/duyet AI) va Test Run
     * (tao, chuyen trang thai, ghi ket qua): chi PM, Tester thuoc du an.
     * Admin (quan tri he thong) va Developer chi xem.
     */
    public Project checkEdit(Long projectId) {
        Project project = projectAccess.check(projectId);
        Role role = CurrentUser.get().getRole();
        if (role == Role.DEVELOPER) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "TESTCASE_FORBIDDEN",
                    "Developer chỉ được xem Test Case và kết quả kiểm thử");
        }
        if (role != Role.PROJECT_MANAGER && role != Role.TESTER) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "TESTCASE_FORBIDDEN",
                    "Admin chỉ được xem; thiết kế và thực thi kiểm thử do PM/Tester của dự án thực hiện");
        }
        return project;
    }

    // ------------------------------------------------------------------ Noi bo

    private TestCase newEntity(Project project, TestCaseDto dto, TestCaseOrigin origin) {
        requireDto(dto);
        Long projectId = project.getId();
        String code = normalize(dto.code());
        if (code == null) {
            code = codeGenerator.next(projectId);
        } else {
            ensureCodeAvailable(projectId, code);
        }
        TestCase tc = new TestCase();
        tc.setProject(project);
        tc.setCode(code);
        tc.setOrigin(origin);
        tc.setCreatedBy(CurrentUser.get());
        apply(tc, projectId, dto);
        return tc;
    }

    /** Cac truong nguoi dung sua duoc. Trang thai/ket qua thuc te do Test Run cap nhat; nguoi phu trach qua assign. */
    private void apply(TestCase tc, Long projectId, TestCaseDto dto) {
        tc.setName(requireText(dto.name(), MAX_NAME_LENGTH, "Tên Test Case"));
        tc.setSteps(requireText(dto.steps(), Integer.MAX_VALUE, "Các bước kiểm thử"));
        tc.setExpectedResult(requireText(dto.expectedResult(), Integer.MAX_VALUE, "Kết quả mong đợi"));
        tc.setPrecondition(blankToNull(dto.precondition()));
        tc.setTestData(blankToNull(dto.testData()));
        tc.setPriority(dto.priority() == null ? Priority.MEDIUM : dto.priority());
        tc.setType(dto.type());
        tc.setTechnique(dto.technique());
        tc.setModule(resolveModule(projectId, dto.moduleId()));
        tc.setRequirement(dto.requirementId() == null ? null : requirementService.get(projectId, dto.requirementId()));
    }

    private ProductModule resolveModule(Long projectId, Long moduleId) {
        if (moduleId == null) {
            return null;
        }
        return moduleRepository.findById(moduleId)
                .filter(m -> m.getProject().getId().equals(projectId))
                .orElseThrow(() -> BusinessException.notFound("Module", moduleId));
    }

    /** Module + toan bo module con chau (loc theo module cha thi thay ca Test Case cua module con). */
    private Set<Long> moduleWithDescendants(Long projectId, Long moduleId) {
        List<ProductModule> modules = moduleRepository.findByProjectId(projectId);
        if (modules.stream().noneMatch(m -> m.getId().equals(moduleId))) {
            throw BusinessException.notFound("Module", moduleId);
        }
        Map<Long, List<Long>> children = new HashMap<>();
        for (ProductModule m : modules) {
            if (m.getParent() != null) {
                children.computeIfAbsent(m.getParent().getId(), k -> new ArrayList<>()).add(m.getId());
            }
        }
        Set<Long> result = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>(List.of(moduleId));
        while (!queue.isEmpty()) {
            Long id = queue.poll();
            if (result.add(id)) {
                queue.addAll(children.getOrDefault(id, List.of()));
            }
        }
        return result;
    }

    private User loadAssignee(Long projectId, Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> BusinessException.notFound("User", userId));
        if (!projectRepository.isOwnerOrMember(projectId, userId)) {
            throw BusinessException.badRequest("ASSIGNEE_NOT_MEMBER", "Người được phân công phải là thành viên dự án");
        }
        if (!user.isActive()) {
            throw BusinessException.badRequest("USER_DISABLED", "Tài khoản '" + user.getUsername() + "' đang bị khóa");
        }
        if (user.getRole() == Role.DEVELOPER) {
            throw BusinessException.badRequest("ASSIGNEE_NOT_TESTER", "Không thể phân công Test Case cho Developer");
        }
        return user;
    }

    private void ensureCodeAvailable(Long projectId, String code) {
        if (code.length() > MAX_CODE_LENGTH) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Mã Test Case tối đa " + MAX_CODE_LENGTH + " ký tự");
        }
        if (testCaseRepository.existsByProjectIdAndCode(projectId, code)) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE_CODE", "Mã Test Case '" + code + "' đã tồn tại");
        }
    }

    private static void requireDto(TestCaseDto dto) {
        if (dto == null) {
            throw BusinessException.badRequest("VALIDATION_ERROR", "Thiếu dữ liệu Test Case");
        }
    }

    private static String requireText(String value, int maxLength, String field) {
        if (value == null || value.isBlank()) {
            throw BusinessException.badRequest("VALIDATION_ERROR", field + " không được để trống");
        }
        String s = value.strip();
        if (s.length() > maxLength) {
            throw BusinessException.badRequest("VALIDATION_ERROR", field + " tối đa " + maxLength + " ký tự");
        }
        return s;
    }

    private static String normalize(String code) {
        return code == null || code.isBlank() ? null : code.strip();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private static int rowNumberOf(String error) {
        Matcher m = ROW_NUMBER.matcher(error);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }
}
