package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.TestAssignmentDto;
import com.tcm.common.dto.UserDto;
import com.tcm.common.enums.AssignmentStatus;

import java.util.List;

/** TV1 - Du an, thanh vien, module, phan cong (SRS 3.2). */
public final class ProjectApi {
    private ProjectApi() {
    }

    // ---------- Du an
    public static List<ProjectDto> list() {
        return ApiClient.get(ApiPaths.PROJECTS, new TypeReference<>() { });
    }

    public static ProjectDto get(long projectId) {
        return ApiClient.get(ApiPaths.PROJECTS + "/" + projectId, new TypeReference<>() { });
    }

    public static ProjectDto create(ProjectDto dto) {
        return ApiClient.post(ApiPaths.PROJECTS, dto, new TypeReference<>() { });
    }

    public static ProjectDto update(long projectId, ProjectDto dto) {
        return ApiClient.put(ApiPaths.PROJECTS + "/" + projectId, dto, new TypeReference<>() { });
    }

    public static void delete(long projectId) {
        ApiClient.delete(ApiPaths.PROJECTS + "/" + projectId);
    }

    // ---------- Thanh vien
    public static List<UserDto> members(long projectId) {
        return ApiClient.get(members(projectId, null), new TypeReference<>() { });
    }

    public static void addMember(long projectId, long userId) {
        ApiClient.post(members(projectId, userId), null, null);
    }

    public static void removeMember(long projectId, long userId) {
        ApiClient.delete(members(projectId, userId));
    }

    // ---------- Module
    public static List<ModuleDto> modules(long projectId) {
        return ApiClient.get(Paths.of(ApiPaths.MODULES, projectId), new TypeReference<>() { });
    }

    public static ModuleDto createModule(long projectId, ModuleDto dto) {
        return ApiClient.post(Paths.of(ApiPaths.MODULES, projectId), dto, new TypeReference<>() { });
    }

    public static ModuleDto updateModule(long projectId, long moduleId, ModuleDto dto) {
        return ApiClient.put(Paths.of(ApiPaths.MODULES, projectId) + "/" + moduleId, dto, new TypeReference<>() { });
    }

    public static void deleteModule(long projectId, long moduleId) {
        ApiClient.delete(Paths.of(ApiPaths.MODULES, projectId) + "/" + moduleId);
    }

    // ---------- Phan cong
    public static List<TestAssignmentDto> assignments(long projectId) {
        return ApiClient.get(Paths.of(ApiPaths.ASSIGNMENTS, projectId), new TypeReference<>() { });
    }

    public static TestAssignmentDto createAssignment(long projectId, TestAssignmentDto dto) {
        return ApiClient.post(Paths.of(ApiPaths.ASSIGNMENTS, projectId), dto, new TypeReference<>() { });
    }

    public static TestAssignmentDto updateAssignment(long projectId, long assignmentId, TestAssignmentDto dto) {
        return ApiClient.put(Paths.of(ApiPaths.ASSIGNMENTS, projectId) + "/" + assignmentId, dto,
                new TypeReference<>() { });
    }

    public static TestAssignmentDto updateAssignmentStatus(long projectId, long assignmentId, AssignmentStatus status) {
        return ApiClient.patch(Paths.of(ApiPaths.ASSIGNMENTS, projectId) + "/" + assignmentId
                + "/status?value=" + status.name(), new TypeReference<>() { });
    }

    public static void deleteAssignment(long projectId, long assignmentId) {
        ApiClient.delete(Paths.of(ApiPaths.ASSIGNMENTS, projectId) + "/" + assignmentId);
    }

    private static String members(long projectId, Long userId) {
        return ApiPaths.PROJECTS + "/" + projectId + "/members" + (userId == null ? "" : "/" + userId);
    }
}
