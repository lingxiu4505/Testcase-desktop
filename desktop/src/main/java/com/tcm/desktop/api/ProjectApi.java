package com.tcm.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tcm.common.api.ApiPaths;
import com.tcm.common.dto.ProjectDto;

import java.util.List;

public final class ProjectApi {
    private ProjectApi() {
    }

    public static List<ProjectDto> list() {
        return ApiClient.get(ApiPaths.PROJECTS, new TypeReference<>() { });
    }

    public static ProjectDto create(ProjectDto dto) {
        return ApiClient.post(ApiPaths.PROJECTS, dto, new TypeReference<>() { });
    }
}
