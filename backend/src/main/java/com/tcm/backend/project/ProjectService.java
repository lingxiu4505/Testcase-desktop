package com.tcm.backend.project;

import com.tcm.backend.shared.BusinessException;
import com.tcm.backend.shared.CurrentUser;
import com.tcm.backend.storage.FileStorageService;
import com.tcm.backend.user.User;
import com.tcm.backend.user.UserMapper;
import com.tcm.backend.user.UserRepository;
import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.TestAssignmentDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.AssignmentStatus;
import com.tcm.common.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * TV1 - Quan ly du an, thanh vien, module, phan cong nhiem vu (SRS 3.2).
 * Moi thao tac tren 1 du an deu qua {@link ProjectAccess}: nguoi ngoai du an -> 403.
 */
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProductModuleRepository moduleRepository;
    private final TestAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final ProjectAccess projectAccess;
    private final FileStorageService fileStorageService;

    // ------------------------------------------------------------------ Du an

    @Transactional(readOnly = true)
    public List<ProjectDto> listMine() {
        User me = CurrentUser.get();
        List<Project> projects = me.getRole() == Role.ADMIN
                ? projectRepository.findAll()
                : projectRepository.findAccessibleBy(me.getId());
        return projects.stream().map(ProjectMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ProjectDto findOne(Long id) {
        return ProjectMapper.toDto(projectAccess.check(id));
    }

    @Transactional
    public ProjectDto create(ProjectDto dto) {
        if (projectRepository.existsByCode(dto.code())) {
            throw BusinessException.badRequest("PROJECT_CODE_TAKEN", "Mã dự án '" + dto.code() + "' đã tồn tại");
        }
        User owner = loadUser(CurrentUser.get().getId());
        Project p = new Project();
        apply(p, dto);
        p.setOwner(owner);
        p.getMembers().add(owner);   // chu du an luon la thanh vien
        return ProjectMapper.toDto(projectRepository.save(p));
    }

    @Transactional
    public ProjectDto update(Long id, ProjectDto dto) {
        Project p = projectAccess.checkManage(id);
        if (projectRepository.existsByCodeAndIdNot(dto.code(), id)) {
            throw BusinessException.badRequest("PROJECT_CODE_TAKEN", "Mã dự án '" + dto.code() + "' đã tồn tại");
        }
        apply(p, dto);
        return ProjectMapper.toDto(p);
    }

    @Transactional
    public void delete(Long id) {
        Project project = projectAccess.checkOwner(id);
        // go tham chieu toi module truoc, de cascade ON DELETE cua CSDL xoa phan con lai khong vuong khoa ngoai
        moduleRepository.detachRequirements(id);
        moduleRepository.detachTestCases(id);
        moduleRepository.detachAssignments(id);
        moduleRepository.detachParents(id);
        projectRepository.delete(project);
        fileStorageService.purgeOrphans();   // anh minh chung cua Bug / ket qua test vua bi xoa theo
    }

    // ------------------------------------------------------------------ Thanh vien

    @Transactional(readOnly = true)
    public List<UserDto> listMembers(Long projectId) {
        Project project = projectAccess.check(projectId);
        // du an tao truoc khi co quy tac "chu du an la thanh vien" -> gop them owner
        Set<User> people = new LinkedHashSet<>(project.getMembers());
        people.add(project.getOwner());
        return people.stream()
                .sorted(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(UserMapper::toDto)
                .toList();
    }

    @Transactional
    public void addMember(Long projectId, Long userId) {
        Project project = projectAccess.checkManage(projectId);
        User user = loadUser(userId);
        if (!user.isActive()) {
            throw BusinessException.badRequest("USER_DISABLED", "Tài khoản '" + user.getUsername() + "' đang bị khóa");
        }
        project.getMembers().add(user);
    }

    @Transactional
    public void removeMember(Long projectId, Long userId) {
        Project project = projectAccess.checkManage(projectId);
        if (project.getOwner().getId().equals(userId)) {
            throw BusinessException.badRequest("OWNER_REQUIRED", "Không thể xóa chủ dự án khỏi danh sách thành viên");
        }
        project.getMembers().removeIf(u -> u.getId().equals(userId));
    }

    // ------------------------------------------------------------------ Module

    @Transactional(readOnly = true)
    public List<ModuleDto> listModules(Long projectId) {
        projectAccess.check(projectId);
        return moduleRepository.findByProjectId(projectId).stream().map(ProjectMapper::toDto).toList();
    }

    @Transactional
    public ModuleDto createModule(Long projectId, ModuleDto dto) {
        Project project = projectAccess.checkManage(projectId);
        ProductModule m = new ProductModule();
        m.setProject(project);
        applyModule(m, dto);
        return ProjectMapper.toDto(moduleRepository.save(m));
    }

    @Transactional
    public ModuleDto updateModule(Long projectId, Long moduleId, ModuleDto dto) {
        projectAccess.checkManage(projectId);
        ProductModule m = loadModule(projectId, moduleId);
        applyModule(m, dto);
        return ProjectMapper.toDto(m);
    }

    @Transactional
    public void deleteModule(Long projectId, Long moduleId) {
        projectAccess.checkManage(projectId);
        ProductModule m = loadModule(projectId, moduleId);
        if (moduleRepository.existsByParentId(moduleId)) {
            throw inUse("Module con còn tồn tại - hãy xóa hoặc chuyển module con trước");
        }
        if (assignmentRepository.existsByModuleId(moduleId)) {
            throw inUse("Module đang được dùng trong phân công nhiệm vụ");
        }
        try {
            moduleRepository.delete(m);
            moduleRepository.flush();   // bat loi khoa ngoai ngay (yeu cau / test case dang tro toi module)
        } catch (DataIntegrityViolationException e) {
            throw inUse("Module đang được dùng bởi yêu cầu hoặc Test Case");
        }
    }

    // ------------------------------------------------------------------ Phan cong nhiem vu

    @Transactional(readOnly = true)
    public List<TestAssignmentDto> listAssignments(Long projectId) {
        projectAccess.check(projectId);
        return assignmentRepository.findByProjectIdOrderByDueDateAscIdAsc(projectId).stream()
                .map(ProjectMapper::toDto)
                .toList();
    }

    @Transactional
    public TestAssignmentDto createAssignment(Long projectId, TestAssignmentDto dto) {
        Project project = projectAccess.checkManage(projectId);
        TestAssignment a = new TestAssignment();
        a.setProject(project);
        applyAssignment(a, projectId, dto);
        return ProjectMapper.toDto(assignmentRepository.save(a));
    }

    @Transactional
    public TestAssignmentDto updateAssignment(Long projectId, Long assignmentId, TestAssignmentDto dto) {
        projectAccess.checkManage(projectId);
        TestAssignment a = loadAssignment(projectId, assignmentId);
        applyAssignment(a, projectId, dto);
        return ProjectMapper.toDto(a);
    }

    /** Nguoi duoc giao tu cap nhat tien do; PM/Admin cap nhat duoc moi nhiem vu. */
    @Transactional
    public TestAssignmentDto updateAssignmentStatus(Long projectId, Long assignmentId, AssignmentStatus status) {
        projectAccess.check(projectId);
        TestAssignment a = loadAssignment(projectId, assignmentId);
        if (!a.getAssignee().getId().equals(CurrentUser.get().getId())) {
            projectAccess.checkManage(projectId);
        }
        a.setStatus(Objects.requireNonNull(status));
        return ProjectMapper.toDto(a);
    }

    @Transactional
    public void deleteAssignment(Long projectId, Long assignmentId) {
        projectAccess.checkManage(projectId);
        assignmentRepository.delete(loadAssignment(projectId, assignmentId));
    }

    // ------------------------------------------------------------------ Tien ich

    /** Lay du an theo id, KHONG kiem tra quyen. Can kiem tra quyen: dung ProjectAccess.check(id). */
    public Project get(Long id) {
        return projectRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Project", id));
    }

    private void apply(Project p, ProjectDto dto) {
        p.setCode(dto.code());
        p.setName(dto.name());
        p.setDescription(dto.description());
        if (dto.status() != null) {
            p.setStatus(dto.status());
        }
        p.setStartDate(dto.startDate());
        p.setEndDate(dto.endDate());
    }

    private void applyModule(ProductModule m, ModuleDto dto) {
        String name = requireText(dto.name(), 150, "MODULE_NAME_REQUIRED", "Tên module");
        ProductModule parent = null;
        if (dto.parentId() != null) {
            parent = loadModule(m.getProject().getId(), dto.parentId());
            // chong vong lap: cha moi khong duoc la chinh no hoac module con chau cua no
            for (ProductModule p = parent; p != null; p = p.getParent()) {
                if (m.getId() != null && p.getId().equals(m.getId())) {
                    throw BusinessException.badRequest("MODULE_CYCLE",
                            "Không thể chọn chính module hoặc module con làm module cha");
                }
            }
        }
        m.setName(name);
        m.setDescription(dto.description());
        m.setParent(parent);
    }

    private void applyAssignment(TestAssignment a, Long projectId, TestAssignmentDto dto) {
        a.setTitle(requireText(dto.title(), 200, "ASSIGNMENT_TITLE_REQUIRED", "Tiêu đề nhiệm vụ"));
        a.setDescription(dto.description());
        a.setDueDate(dto.dueDate());
        if (dto.assigneeId() == null) {
            throw BusinessException.badRequest("ASSIGNEE_REQUIRED", "Chưa chọn người được phân công");
        }
        if (!projectRepository.isOwnerOrMember(projectId, dto.assigneeId())) {
            throw BusinessException.badRequest("ASSIGNEE_NOT_MEMBER", "Người được phân công phải là thành viên dự án");
        }
        a.setAssignee(loadUser(dto.assigneeId()));
        a.setModule(dto.moduleId() == null ? null : loadModule(projectId, dto.moduleId()));
        if (dto.status() != null) {
            a.setStatus(dto.status());
        }
    }

    private ProductModule loadModule(Long projectId, Long moduleId) {
        return moduleRepository.findById(moduleId)
                .filter(m -> m.getProject().getId().equals(projectId))
                .orElseThrow(() -> BusinessException.notFound("Module", moduleId));
    }

    private TestAssignment loadAssignment(Long projectId, Long assignmentId) {
        return assignmentRepository.findById(assignmentId)
                .filter(a -> a.getProject().getId().equals(projectId))
                .orElseThrow(() -> BusinessException.notFound("Assignment", assignmentId));
    }

    private User loadUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> BusinessException.notFound("User", userId));
    }

    private static String requireText(String value, int maxLength, String code, String field) {
        if (value == null || value.isBlank()) {
            throw BusinessException.badRequest(code, field + " không được để trống");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw BusinessException.badRequest(code, field + " tối đa " + maxLength + " ký tự");
        }
        return trimmed;
    }

    private static BusinessException inUse(String message) {
        return new BusinessException(HttpStatus.CONFLICT, "MODULE_IN_USE", message);
    }
}
