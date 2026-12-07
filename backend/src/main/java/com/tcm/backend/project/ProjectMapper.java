package com.tcm.backend.project;

import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;
import com.tcm.common.dto.TestAssignmentDto;

public final class ProjectMapper {
    private ProjectMapper() {
    }

    public static ProjectDto toDto(Project p) {
        return new ProjectDto(p.getId(), p.getCode(), p.getName(), p.getDescription(),
                p.getStatus(), p.getStartDate(), p.getEndDate());
    }

    public static ModuleDto toDto(ProductModule m) {
        return new ModuleDto(m.getId(), m.getProject().getId(),
                m.getParent() == null ? null : m.getParent().getId(), m.getName(), m.getDescription());
    }

    public static TestAssignmentDto toDto(TestAssignment a) {
        return new TestAssignmentDto(a.getId(), a.getProject().getId(),
                a.getModule() == null ? null : a.getModule().getId(),
                a.getModule() == null ? null : a.getModule().getName(),
                a.getAssignee().getId(), a.getAssignee().getFullName(),
                a.getTitle(), a.getDescription(), a.getDueDate(), a.getStatus());
    }
}
