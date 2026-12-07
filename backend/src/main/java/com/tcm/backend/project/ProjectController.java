package com.tcm.backend.project;

import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.TestAssignmentDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.AssignmentStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * TV1 - REST du an (SRS 3.2). Duong dan con (/{projectId}/modules, /{projectId}/assignments)
 * khop voi ApiPaths.MODULES va ApiPaths.ASSIGNMENTS.
 * Vai tro kiem tra bang @PreAuthorize; quyen theo du an kiem tra trong service (ProjectAccess).
 */
@RestController
@RequestMapping(ApiPaths.PROJECTS)
@RequiredArgsConstructor
public class ProjectController {

    private static final String MANAGERS = "hasAnyRole('ADMIN','PROJECT_MANAGER')";

    private final ProjectService projectService;

    // ---------- Du an
    @GetMapping
    public List<ProjectDto> list() {
        return projectService.listMine();
    }

    @GetMapping("/{id}")
    public ProjectDto get(@PathVariable Long id) {
        return projectService.findOne(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(MANAGERS)
    public ProjectDto create(@Valid @RequestBody ProjectForm form) {
        return projectService.create(form.toDto());
    }

    @PutMapping("/{id}")
    @PreAuthorize(MANAGERS)
    public ProjectDto update(@PathVariable Long id, @Valid @RequestBody ProjectForm form) {
        return projectService.update(id, form.toDto());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(MANAGERS)
    public void delete(@PathVariable Long id) {
        projectService.delete(id);
    }

    // ---------- Thanh vien
    @GetMapping("/{id}/members")
    public List<UserDto> members(@PathVariable Long id) {
        return projectService.listMembers(id);
    }

    @PostMapping("/{id}/members/{userId}")
    @PreAuthorize(MANAGERS)
    public void addMember(@PathVariable Long id, @PathVariable Long userId) {
        projectService.addMember(id, userId);
    }

    @DeleteMapping("/{id}/members/{userId}")
    @PreAuthorize(MANAGERS)
    public void removeMember(@PathVariable Long id, @PathVariable Long userId) {
        projectService.removeMember(id, userId);
    }

    // ---------- Module
    @GetMapping("/{projectId}/modules")
    public List<ModuleDto> modules(@PathVariable Long projectId) {
        return projectService.listModules(projectId);
    }

    @PostMapping("/{projectId}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(MANAGERS)
    public ModuleDto createModule(@PathVariable Long projectId, @RequestBody ModuleDto dto) {
        return projectService.createModule(projectId, dto);
    }

    @PutMapping("/{projectId}/modules/{moduleId}")
    @PreAuthorize(MANAGERS)
    public ModuleDto updateModule(@PathVariable Long projectId, @PathVariable Long moduleId,
                                  @RequestBody ModuleDto dto) {
        return projectService.updateModule(projectId, moduleId, dto);
    }

    @DeleteMapping("/{projectId}/modules/{moduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(MANAGERS)
    public void deleteModule(@PathVariable Long projectId, @PathVariable Long moduleId) {
        projectService.deleteModule(projectId, moduleId);
    }

    // ---------- Phan cong nhiem vu
    @GetMapping("/{projectId}/assignments")
    public List<TestAssignmentDto> assignments(@PathVariable Long projectId) {
        return projectService.listAssignments(projectId);
    }

    @PostMapping("/{projectId}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(MANAGERS)
    public TestAssignmentDto createAssignment(@PathVariable Long projectId, @RequestBody TestAssignmentDto dto) {
        return projectService.createAssignment(projectId, dto);
    }

    @PutMapping("/{projectId}/assignments/{assignmentId}")
    @PreAuthorize(MANAGERS)
    public TestAssignmentDto updateAssignment(@PathVariable Long projectId, @PathVariable Long assignmentId,
                                              @RequestBody TestAssignmentDto dto) {
        return projectService.updateAssignment(projectId, assignmentId, dto);
    }

    /** Thanh vien duoc giao tu cap nhat trang thai -> khong gioi han vai tro o day. */
    @PatchMapping("/{projectId}/assignments/{assignmentId}/status")
    public TestAssignmentDto updateAssignmentStatus(@PathVariable Long projectId, @PathVariable Long assignmentId,
                                                    @RequestParam AssignmentStatus value) {
        return projectService.updateAssignmentStatus(projectId, assignmentId, value);
    }

    @DeleteMapping("/{projectId}/assignments/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(MANAGERS)
    public void deleteAssignment(@PathVariable Long projectId, @PathVariable Long assignmentId) {
        projectService.deleteAssignment(projectId, assignmentId);
    }
}
