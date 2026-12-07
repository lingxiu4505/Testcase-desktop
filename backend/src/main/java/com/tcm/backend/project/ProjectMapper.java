package com.tcm.backend.project;

import com.tcm.common.dto.ModuleDto;
import com.tcm.common.dto.ProjectDto;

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
}
